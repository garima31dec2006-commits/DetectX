# DetectX — AI-Powered Transaction Fraud Detection System

DetectX is a Java 17 web application (Jakarta Servlet 6 / JSP + JSTL, H2, Weka RandomForest, Chart.js) that scores financial transactions in real time using a hybrid **ML + deterministic rule engine**, enforces role-based security and CSRF protection, and provides a full analyst case-review and model-retraining console.

> **Important disclosure:** The bundled dataset (`src/main/resources/training-transactions.csv`, 600 rows) and demo seed transactions (`DemoDataSeeder`) are **synthetic data for academic and demonstration purposes only**. Model metrics reflect 10-fold cross-validation on this synthetic dataset and are not validated for production financial decisions.

---

## 1. Architecture & Layers

```mermaid
flowchart TD
    Browser["Browser (JSP/JSTL + style.css + app.js + Chart.js)"]
    Filters["Filter Chain: SecurityHeadersFilter -> AuthFilter -> CsrfFilter"]
    Controllers["Servlets: Auth, Register, Logout, User, Result, Admin, Cases, Case, Model, Export, StatsApi, Audit, Error"]
    Services["Services: DetectionService -> RuleEngine + MlFraudModel (Weka) + ModelEvaluator + PasswordHasher"]
    DAOs["DAOs: TransactionDao, UserDao, SettingsDao, LocationDao, AuditDao, ModelRunDao"]
    DB["H2 Database (~/frauddb2, JdbcConnectionPool)"]

    Browser --> Filters --> Controllers --> Services --> DAOs --> DB
```

### Package Layout
- `in.guvi.fraud.AppListener` — initializes H2 schema/pool, trains initial model with 10-fold CV, wires DAOs/services into `ServletContext`.
- `in.guvi.fraud.db` — `Database` (pooled H2 connections, idempotent schema migrations, indexes), `DemoDataSeeder` (60 transactions across 14 days).
- `in.guvi.fraud.model` — `Transaction`, `User`, `ModelRun`, `AuditEntry`, `LocationInfo`.
- `in.guvi.fraud.dao` — parameterized JDBC DAOs (`TransactionDao`, `UserDao`, `SettingsDao`, `LocationDao`, `AuditDao`, `ModelRunDao`).
- `in.guvi.fraud.service` — `DetectionService`, `RuleEngine`, `MlFraudModel`, `ModelEvaluator`, `PasswordHasher`.
- `in.guvi.fraud.web.filter` — `SecurityHeadersFilter`, `AuthFilter`, `CsrfFilter` (ordered explicitly in `WEB-INF/web.xml`).
- `in.guvi.fraud.web` — `AuthServlet`, `RegisterServlet`, `LogoutServlet`, `UserServlet`, `ResultServlet`, `AdminServlet`, `CasesServlet`, `CaseServlet`, `ModelServlet`, `ExportServlet`, `StatsApiServlet`, `AuditServlet`, `ErrorServlet`.
- `in.guvi.fraud.util` — `Validator`, `Csrf`, `Flash`, `CsvUtil`.
- `src/main/webapp/WEB-INF/views/*.jsp` — protected JSP views (cannot be requested directly).

---

## 2. Database Schema (ER Diagram)

```mermaid
erDiagram
    USERS ||--o{ TRANSACTIONS : "owns (user_id)"
    LOCATIONS ||--o{ TRANSACTIONS : "referenced by name"

    USERS {
        bigint id PK
        varchar username UK
        varchar full_name
        varchar password_hash
        varchar role
        varchar customer_id
        timestamp created_at
    }
    TRANSACTIONS {
        bigint id PK
        bigint user_id FK
        varchar customer_id
        decimal amount
        varchar payment_method
        varchar location
        timestamp created_at
        int risk_score
        varchar decision
        varchar explanation
        int recent_count
        double ml_probability
        double amount_ratio
        boolean night
        boolean new_location
        boolean reviewed
        varchar review_note
        varchar review_outcome
        varchar reviewed_by
        timestamp reviewed_at
    }
    LOCATIONS {
        varchar name PK
        varchar risk_tier
    }
    SETTINGS {
        varchar setting_key PK
        varchar setting_value
    }
    AUDIT_LOG {
        bigint id PK
        varchar actor
        varchar action
        varchar detail
        timestamp created_at
    }
    MODEL_RUNS {
        bigint id PK
        timestamp trained_at
        varchar trained_by
        int seed_rows
        int feedback_rows
        double accuracy
        double fraud_precision
        double fraud_recall
        double fraud_f1
        double auc
        int tp
        int fp
        int tn
        int fn
    }
```

---

## 3. Hybrid Fraud Scoring & ML Pipeline

1. **7 Engineered Features**:
   - `amount` (INR transaction amount)
   - `highRiskLocation` (from `locations.risk_tier = 'HIGH'`)
   - `unverifiedPayment` (`Unverified Wallet` or `Gift Card`)
   - `recentCount` (customer transactions in the past 60 minutes)
   - `amountRatio` (current amount divided by customer's historical average)
   - `night` (`23:00–05:59`)
   - `newLocation` (first time this established customer transacts from this location)
2. **ML Scoring (`MlFraudModel` + `ModelEvaluator`)**:
   - Weka `RandomForest` (100 trees, max depth 10, seed 42) trained on 600 synthetic seed rows plus analyst-reviewed labeled cases (`review_outcome IN ('FRAUD', 'LEGITIMATE')`).
   - Evaluated via **10-fold cross-validation** recording Accuracy, Fraud Precision, Fraud Recall, Fraud F1, ROC AUC, and Confusion Matrix (`TP`, `FP`, `TN`, `FN`) into `model_runs`.
3. **Deterministic `RuleEngine`**:
   - Applies calibrated score floors (`>= ₹20,000` -> 30, `>= ₹50,000` -> 45, high-risk location -> 35, unverified payment -> 30, velocity `>= 3/hr` -> 35, `amountRatio >= 4x` -> 30, night + new location -> 30, plus compound multi-rule escalation) so triggered reasons align consistently with `CHECK` / `REVIEW` thresholds.
4. **Final Score & Decision**:
   - `riskScore = min(max(round(mlProbability * 100), ruleScore), 100)`
   - Mapped to `APPROVED`, `CHECK`, or `REVIEW` using configurable thresholds in `settings` (default `CHECK = 30`, `REVIEW = 60`).

---

## 4. Endpoints Reference

| Route | Method(s) | Role | Purpose |
|---|---|---|---|
| `/login` | GET, POST | Public | PBKDF2 sign-in with session regeneration |
| `/register` | GET, POST | Public | Customer self-registration (`role='user'`) |
| `/logout` | POST | Authenticated | CSRF-protected sign-out |
| `/user` | GET, POST | `user` | Submit transaction & view own history |
| `/user/result?id=` | GET | `user` | Risk meter, ML/rule breakdown (owner-checked) |
| `/admin` | GET, POST | `admin` | KPIs, Chart.js overview, thresholds, locations |
| `/admin/cases` | GET | `admin` | Search, decision/review filters, pagination |
| `/admin/case?id=` | GET, POST | `admin` | Case detail, prev/next nav, FRAUD/LEGITIMATE review |
| `/admin/model` | GET, POST | `admin` | 10-fold CV metrics, confusion matrix, retrain |
| `/admin/export` | GET | `admin` | Filtered CSV export (formula-injection safe) |
| `/admin/api/stats` | GET | `admin` | JSON telemetry for Chart.js |
| `/admin/audit` | GET | `admin` | Paginated security & operations audit log |
| `/error` | GET/POST | Container | Safe error view without stack traces |

---

## 5. Security Controls

- **Password Storage**: `PBKDF2WithHmacSHA256` (65,536 iterations, 16-byte random salt, constant-time `MessageDigest.isEqual`).
- **Session Hardening**: Pre-login session invalidated on sign-in, 30-minute timeout, `HttpOnly` cookie, cookie-only tracking.
- **CSRF Protection**: `CsrfFilter` verifies per-session `SecureRandom` `_csrf` tokens on every POST request (including `/logout`).
- **Role & Ownership Enforcement**: `AuthFilter` protects `/user/*` and `/admin/*`; `ResultServlet` and `UserServlet` enforce ownership via `user_id`/`customer_id`; role is never accepted from client forms.
- **XSS & CSP**: All JSPs reside under `/WEB-INF/views/` and escape output via JSTL `<c:out>`; `SecurityHeadersFilter` sets `Content-Security-Policy` (`script-src 'self'`), `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, and `Cache-Control: no-store`.
- **SQL & CSV Safety**: 100% parameterized JDBC queries (`PreparedStatement`) and spreadsheet formula-injection neutralization (`CsvUtil`).

---

## 6. Build, Test, and Run

### Prerequisites
- JDK 17+
- Apache Maven 3.9+
- Apache Tomcat 10.1.x (Jakarta EE 10 / Servlet 6.0)

### Build & Run Automated Tests
```powershell
mvn clean test package
```
- Runs the JUnit 5 test suite (`PasswordHasherTest`, `ValidatorTest`, `RuleEngineTest`, `MlFraudModelTest`, `DetectionServiceAndDaoTest`).
- Produces `target/ai-fraud-detection.war`.

### Deploy on Tomcat 10.1
1. Copy `target\ai-fraud-detection.war` to `<TOMCAT_HOME>\webapps\`.
2. Start Tomcat (`startup.bat`).
3. Open `http://localhost:8080/ai-fraud-detection/`.

> **Schema Note:** If upgrading from an older pre-v2 `~/frauddb2.mv.db`, delete `~/frauddb2.mv.db` before first launch if you want the 60 demo transactions seeded cleanly; additive `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` migrations also preserve existing rows.

### Demo Accounts (Seeded on First Launch)
| Role | Username | Password | Customer ID |
|---|---|---|---|
| Customer (`user`) | `user` | `user123` | `CUST-1001` |
| Analyst (`admin`) | `admin` | `admin123` | — |

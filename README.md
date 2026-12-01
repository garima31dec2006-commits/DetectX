# DetectX — AI-Powered Transaction Fraud Detection System

DetectX is a full-stack **Java 17** web application built on **Jakarta Servlet 6.0 / JSP 3.1 / JSTL 3.0**, **H2 Database**, **Weka RandomForest**, and **Chart.js 4.x**. It scores financial transactions in real time using a hybrid **Machine Learning + Deterministic Rule Engine**, enforces session-hardened role-based access control and CSRF protection, and gives fraud analysts a complete case investigation, telemetry, CSV export, audit logging, and model-retraining console.

> **Synthetic Data Disclosure:** The bundled training dataset (`src/main/resources/training-transactions.csv`, 600 synthetic rows) and first-run demo transaction seed (`DemoDataSeeder`, 60 transactions over 14 days) are **synthetic demonstration data only**. Cross-validation metrics reflect evaluation on this synthetic dataset and are **not** validated for real-world financial or production banking decisions.

---

## Table of Contents
1. [Key Capabilities](#1-key-capabilities)
2. [System Architecture](#2-system-architecture)
3. [Database Schema & Entity-Relationship Diagram](#3-database-schema--entity-relationship-diagram)
4. [Hybrid Fraud Detection Pipeline (ML + Rules)](#4-hybrid-fraud-detection-pipeline-ml--rules)
5. [Endpoints & API Reference](#5-endpoints--api-reference)
6. [Security Architecture](#6-security-architecture)
7. [Prerequisites, Build & Run](#7-prerequisites-build--run)
8. [Demo Accounts & End-to-End Walkthrough](#8-demo-accounts--end-to-end-walkthrough)
9. [Automated Test Suite](#9-automated-test-suite)
10. [Troubleshooting](#10-troubleshooting)

---

## 1. Key Capabilities

### Customer Portal (`/user`, `/user/result`)
- **Self-Service Registration & Login (`/register`, `/login`)**: New customers register with full name, username, and password (minimum 6 characters); the server automatically assigns a sequential `CUST-XXXX` customer ID and `user` role.
- **Session-Bound Submissions**: `userId` and `customerId` are read strictly from the authenticated server session—never from client form parameters.
- **Strict Validation & Form Preservation**: Validates amounts (`₹0.01` – `₹1,00,00,000.00`, max 2 decimals), whitelisted payment methods, and database-backed locations while preserving user inputs on validation errors.
- **Dedicated Risk Assessment Page (`/user/result?id=`)**: Displays a visual `0–100` risk gauge with live `CHECK`/`REVIEW` threshold markers, ML fraud probability, 1-hour velocity, amount-vs-average ratio, night/new-location indicators, and plain-English explanation bullets.
- **Scoped Transaction History**: Users see only their own transactions (`user_id` or `customer_id`).

### Fraud Analyst / Admin Console (`/admin/*`)
- **Executive Telemetry Dashboard (`/admin`)**:
  - Real-time KPI cards (Total Transactions, Flagged Cases + Pending Review count, Reviewed Cases, Latest 10-Fold CV Model Accuracy).
  - Three offline-bundled **Chart.js 4.x** visualizations fed by `/admin/api/stats`: 14-day Volume vs. Flagged trend, Decision Distribution (`APPROVED` / `CHECK` / `REVIEW`), and Average Risk & Flagged Count by Payment Method.
  - Live-previewed `CHECK` and `REVIEW` threshold configuration (`1 <= CHECK < REVIEW <= 100`).
  - Dynamic **Locations & Risk Tiers** manager (`NORMAL` / `HIGH`).
- **Searchable Case Explorer (`/admin/cases`)**: Full-text search across customer ID, location, payment method, and review notes; filters by decision (`ALL`, `FLAGGED`, `REVIEW`, `CHECK`, `APPROVED`) and review status (`ALL`, `UNREVIEWED`, `REVIEWED`, `FRAUD`, `LEGITIMATE`); server-side pagination (20 rows/page).
- **Case Detail & Analyst Review (`/admin/case?id=`)**: Full signal breakdown, newer/older case navigation, and structured review workflow requiring an outcome (`FRAUD` or `LEGITIMATE`) plus analyst note, recording `reviewed_by` and `reviewed_at`.
- **Model Management & Evaluation (`/admin/model`)**: Displays 10-fold cross-validation metrics (**Accuracy**, **Fraud Precision**, **Fraud Recall**, **Fraud F1**, **ROC AUC**, and **Confusion Matrix** `TP/FP/TN/FN`), training run history, and one-click retraining combining the 600-row seed CSV with analyst-reviewed feedback cases.
- **CSV Export (`/admin/export`)**: Streams filtered transactions as RFC-4180 CSV with spreadsheet formula-injection neutralization (`=`, `+`, `-`, `@`, `\t`, `\r`).
- **Audit Log (`/admin/audit`)**: Paginated trail of security and operational events (`LOGIN_SUCCESS`, `LOGIN_FAILED`, `LOGOUT`, `USER_REGISTERED`, `TX_SUBMITTED`, `CASE_REVIEWED`, `THRESHOLDS_UPDATED`, `LOCATION_UPDATED`, `LOCATION_DELETED`, `MODEL_RETRAINED`, `CSV_EXPORTED`).
- **Dark / Light Theme**: Persisted via `localStorage` in CSP-compliant external JS.

---

## 2. System Architecture

```mermaid
flowchart TD
    Browser["Browser (WEB-INF/views/*.jsp + style.css + app.js + Chart.js)"]
    Filters["Filter Chain (web.xml order): SecurityHeadersFilter -> AuthFilter -> CsrfFilter"]
    Controllers["Servlets: Auth, Register, Logout, User, Result, Admin, Cases, Case, Model, Export, StatsApi, Audit, Error"]
    Services["Services: DetectionService -> RuleEngine + MlFraudModel (Weka) + ModelEvaluator + PasswordHasher"]
    DAOs["DAOs: TransactionDao, UserDao, SettingsDao, LocationDao, AuditDao, ModelRunDao"]
    DB["H2 Database (~/frauddb2, JdbcConnectionPool)"]

    Browser -->|HTTP GET / POST| Filters
    Filters --> Controllers
    Controllers --> Services
    Services --> DAOs
    Controllers --> DAOs
    DAOs --> DB
```

### Example Request Lifecycle (`POST /user`)
1. Browser submits transaction form (`amount`, `paymentMethod`, `location`, `_csrf`).
2. `SecurityHeadersFilter` attaches `CSP`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, and `Cache-Control: no-store`.
3. `AuthFilter` verifies an active session with `role == "user"`.
4. `CsrfFilter` validates `_csrf` in constant time against the session token.
5. `UserServlet` validates fields via `Validator`, binds `userId` and `customerId` from `HttpSession`, and calls `DetectionService.evaluate(tx)`.
6. `DetectionService` extracts the 7 features from H2 + `LocationDao`, computes ML probability (`MlFraudModel`) and deterministic floor (`RuleEngine`), maps the composite score using `SettingsDao` thresholds, and persists via `TransactionDao.save(tx)`.
7. `AuditDao` records `TX_SUBMITTED`, and `UserServlet` redirects (`PRG`) to `/user/result?id=<id>` so browser refresh cannot double-submit.

### Package Structure
```text
src/
├── main/
│   ├── java/in/guvi/fraud/
│   │   ├── AppListener.java                # Startup DB init, initial model train, DI wiring
│   │   ├── db/
│   │   │   ├── Database.java               # H2 JdbcConnectionPool, schema migrations, indexes, seeds
│   │   │   └── DemoDataSeeder.java         # Seeds 60 transactions over 14 days if table empty
│   │   ├── model/
│   │   │   ├── AuditEntry.java
│   │   │   ├── LocationInfo.java
│   │   │   ├── ModelRun.java
│   │   │   ├── Transaction.java
│   │   │   └── User.java
│   │   ├── dao/
│   │   │   ├── AuditDao.java
│   │   │   ├── LocationDao.java
│   │   │   ├── ModelRunDao.java
│   │   │   ├── SettingsDao.java
│   │   │   ├── TransactionDao.java
│   │   │   └── UserDao.java
│   │   ├── service/
│   │   │   ├── DetectionService.java       # Feature engineering + hybrid scoring orchestrator
│   │   │   ├── MlFraudModel.java           # Weka RandomForest (seed + feedback training)
│   │   │   ├── ModelEvaluator.java         # 10-fold CV metrics + confusion matrix
│   │   │   ├── PasswordHasher.java         # PBKDF2WithHmacSHA256
│   │   │   └── RuleEngine.java             # Calibrated fraud rules + compound escalation
│   │   ├── util/
│   │   │   ├── Csrf.java
│   │   │   ├── CsvUtil.java
│   │   │   ├── Flash.java
│   │   │   └── Validator.java
│   │   └── web/
│   │       ├── filter/
│   │       │   ├── AuthFilter.java
│   │       │   ├── CsrfFilter.java
│   │       │   └── SecurityHeadersFilter.java
│   │       ├── AdminServlet.java
│   │       ├── AuditServlet.java
│   │       ├── AuthServlet.java
│   │       ├── CaseServlet.java
│   │       ├── CasesServlet.java
│   │       ├── ErrorServlet.java
│   │       ├── ExportServlet.java
│   │       ├── LogoutServlet.java
│   │       ├── ModelServlet.java
│   │       ├── RegisterServlet.java
│   │       ├── ResultServlet.java
│   │       ├── StatsApiServlet.java
│   │       └── UserServlet.java
│   ├── resources/
│   │   └── training-transactions.csv       # 600-row 7-feature synthetic training dataset
│   └── webapp/
│       ├── WEB-INF/
│       │   ├── web.xml                     # Ordered filters, error pages, 30-min HttpOnly session
│       │   └── views/                      # Protected JSP views (unreachable directly)
│       ├── js/
│       │   ├── app.js
│       │   ├── admin-charts.js
│       │   └── chart.umd.min.js            # Offline Chart.js 4.4.7 bundle
│       └── style.css
└── test/java/in/guvi/fraud/                # JUnit 5 test suite (12 tests)
```

---

## 3. Database Schema & Entity-Relationship Diagram

H2 file database location: `~/frauddb2` (`jdbc:h2:file:<user.home>/frauddb2;AUTO_SERVER=TRUE`), managed via `JdbcConnectionPool` (max 20 connections) with automatic `CREATE TABLE IF NOT EXISTS`, `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`, and performance indexes (`idx_tx_customer_time`, `idx_tx_decision`, `idx_tx_created`, `idx_tx_user_id`, `idx_audit_created`).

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

### Seed Data Created on First Startup
- **Users** (only when `users` is empty): `user` (`CUST-1001`, role `user`) and `admin` (role `admin`), hashed at runtime with `PasswordHasher`.
- **Settings** (inserted only if missing): `check = 30`, `review = 60`.
- **Locations** (only when `locations` is empty): `Delhi`, `Mumbai`, `Bengaluru`, `Chennai`, `Kolkata`, `Hyderabad`, `Pune`, `Greater Noida` (`NORMAL`); `Unknown / VPN`, `High-risk region (demo)` (`HIGH`).
- **Demo Transactions** (only when `transactions` is empty): 60 transactions spread over the last 14 days across `CUST-1001`, `CUST-1002`, and `CUST-1003` with mixed decisions and pre-reviewed samples.

---

## 4. Hybrid Fraud Detection Pipeline (ML + Rules)

### Engineered Features (7)
| Feature | Source | Description |
|---|---|---|
| `amount` | Form input | Transaction amount in INR (`0.01` – `10,000,000.00`) |
| `highRiskLocation` | `LocationDao` | `1` if `locations.risk_tier == 'HIGH'`, else `0` |
| `unverifiedPayment` | Payment method | `1` for `Unverified Wallet` or `Gift Card`, else `0` |
| `recentCount` | `TransactionDao.recent` | Number of customer transactions in the prior 60 minutes |
| `amountRatio` | `TransactionDao.averageAmountForCustomer` | `amount / customer_avg_amount` (`1.0` for first transaction) |
| `night` | `createdAt` hour | `1` if hour `>= 23` or `< 6`, else `0` |
| `newLocation` | `TransactionDao.hasVisitedLocation` | `1` if established customer has never used this location |

### Calibrated Rule Engine (`RuleEngine`)
Every triggered indicator enforces a minimum score floor aligned with default thresholds (`CHECK = 30`, `REVIEW = 60`) so explanations never contradict decisions:
- Amount `>= ₹50,000` -> floor **45**
- Amount `>= ₹20,000` -> floor **30**
- High-risk / VPN / unknown location -> floor **35**
- Unverified payment method -> floor **30**
- High velocity (`>= 3` transactions in 1 hour) -> floor **35**
- Amount spike (`>= 4.0x` customer average) -> floor **30**
- Late night + new location -> floor **30**
- **Compound escalation**: `2+` triggered rules -> `floor = max(floor, min(95, 45 + 12 * triggeredRules))`

### Composite Decision
`riskScore = min(max(round(mlProbability * 100), ruleScore), 100)`
- `riskScore >= reviewThreshold` -> **REVIEW**
- `riskScore >= checkThreshold` -> **CHECK**
- Otherwise -> **APPROVED**

---

## 5. Endpoints & API Reference

| Route | Methods | Role | Parameters / Payload | Behavior |
|---|---|---|---|---|
| `/` | `GET` | Any | — | Redirects to `/admin`, `/user`, or `/login` |
| `/login` | `GET`, `POST` | Public | `username`, `password`, `_csrf` | Authenticates via PBKDF2; regenerates session |
| `/register` | `GET`, `POST` | Public | `fullName`, `username`, `password`, `confirmPassword`, `_csrf` | Creates `user` account with `CUST-XXXX` |
| `/logout` | `POST` | Authenticated | `_csrf` | Invalidates session and logs `LOGOUT` |
| `/user` | `GET`, `POST` | `user` | `amount`, `paymentMethod`, `location`, `_csrf` | Lists own tx; evaluates & saves new tx -> `/user/result` |
| `/user/result` | `GET` | `user` | `id` | Owner-verified risk assessment breakdown |
| `/admin` | `GET`, `POST` | `admin` | `action` (`settings`, `location_upsert`, `location_delete`, `review`, `retrain`), `_csrf` | KPIs, charts, thresholds, location tiers, latest flagged queue |
| `/admin/cases` | `GET` | `admin` | `q`, `decision`, `review`, `page` | Filtered & paginated case explorer |
| `/admin/case` | `GET`, `POST` | `admin` | `id`, `outcome` (`FRAUD`/`LEGITIMATE`), `note`, `_csrf` | Case inspection, prev/next nav, analyst review |
| `/admin/model` | `GET`, `POST` | `admin` | `_csrf` | 10-fold CV metrics, confusion matrix, retrain with feedback |
| `/admin/export` | `GET` | `admin` | `q`, `decision`, `review` | Downloads filtered RFC-4180 CSV |
| `/admin/api/stats` | `GET` | `admin` | — | JSON `{ daily, decisions, paymentMethods }` for Chart.js |
| `/admin/audit` | `GET` | `admin` | `page` | Paginated audit log |
| `/error` | `GET`/`POST` | Container | — | Custom error view (`400`, `403`, `404`, `405`, `500`) |

---

## 6. Security Architecture

| Threat | Mitigation Implemented |
|---|---|
| Credential theft / weak storage | `PBKDF2WithHmacSHA256` (65,536 iterations, 16-byte random salt, constant-time `MessageDigest.isEqual`) |
| Client-forged roles / IDs | `role` is stored in DB only; `userId` and `customerId` are read from `HttpSession` |
| Session fixation / hijacking | Pre-login session invalidated on login; `HttpOnly` cookie; 30-min timeout; cookie-only tracking |
| Cross-Site Request Forgery (CSRF) | `CsrfFilter` checks per-session `SecureRandom` `_csrf` on all POST requests including `/logout` |
| Cross-Site Scripting (XSS) | All JSPs under `/WEB-INF/views/` use `<c:out>`; strict CSP (`script-src 'self'`, no inline scripts) |
| Direct JSP access & info leakage | JSPs unreachable directly; `web.xml` routes errors to `ErrorServlet` without stack traces |
| SQL injection | 100% parameterized `PreparedStatement` queries across all DAOs |
| CSV formula injection | `CsvUtil.cell` prefixes values starting with `=`, `+`, `-`, `@`, `\t`, or `\r` with `'` |

---

## 7. Prerequisites, Build & Run

### Prerequisites
- **JDK 17+** (tested with OpenJDK 25 / `--release 17`)
- **Apache Maven 3.9+**

### Option A — Run Immediately with Maven + Jetty 12 (Recommended, Zero External Server Setup)
`pom.xml` includes `jetty-ee10-maven-plugin` configured for Jakarta EE 10 on port `8081` (override with `-Djetty.http.port=8080` if port `8080` is free):
```powershell
mvn clean test jetty:run
```
Open in your browser:
`http://localhost:8081/ai-fraud-detection/`

### Option B — Build WAR & Deploy to Apache Tomcat 10.1.x
> Note: DetectX targets **Jakarta EE 10 / Servlet 6.0** (`jakarta.servlet.*`). It requires **Apache Tomcat 10.1.x** (Tomcat 9.x uses legacy `javax.servlet.*` and is not compatible).

```powershell
mvn clean test package
```
1. Copy `target\ai-fraud-detection.war` into `<TOMCAT_10_HOME>\webapps\`.
2. Start Tomcat (`<TOMCAT_10_HOME>\bin\startup.bat`).
3. Open `http://localhost:8080/ai-fraud-detection/`.

---

## 8. Demo Accounts & End-to-End Walkthrough

| Role | Username | Password | Assigned Customer ID |
|---|---|---|---|
| Customer (`user`) | `user` | `user123` | `CUST-1001` |
| Fraud Analyst (`admin`) | `admin` | `admin123` | — |

1. **Customer Check**: Sign in as `user` / `user123` -> click **Low-risk sample** -> submit -> inspect the `APPROVED` gauge on `/user/result`. Return to `/user`, click **High-risk sample** (`₹75,000`, `Gift Card`, `Unknown / VPN`) -> submit -> inspect the `REVIEW` gauge and triggered rule breakdown.
2. **Analyst Review**: Sign out (POST button) and sign in as `admin` / `admin123` -> view KPIs and Chart.js charts on `/admin` -> open **Cases** (`/admin/cases`), filter by `FLAGGED` -> click **Open** on the `₹75,000` case -> mark it as `FRAUD` with a note.
3. **Model Feedback Loop**: Go to **Model & Metrics** (`/admin/model`) -> click **Retrain & Evaluate Model** -> observe the updated training row count (`600 + feedback`), 10-fold CV Accuracy, Precision, Recall, F1, ROC AUC, and confusion matrix.
4. **CSV Export & Audit**: Export filtered cases from `/admin/cases` and inspect all logged actions in `/admin/audit`.

---

## 9. Automated Test Suite

Run all 12 JUnit 5 tests (uses isolated in-memory H2 databases without modifying `~/frauddb2`):
```powershell
mvn test
```

| Test Class | Tests | Coverage |
|---|---|---|
| `PasswordHasherTest` | 2 | Unique salting, PBKDF2 verification, malformed/empty handling |
| `ValidatorTest` | 4 | Amount bounds/decimals, payment whitelist, thresholds, outcomes, CSV injection |
| `RuleEngineTest` | 3 | Clean baseline, G7 floor alignment (`>= 30`), compound escalation |
| `MlFraudModelTest` | 2 | 600-row 10-fold CV metrics, clean vs. risky probability separation, feedback retraining |
| `DetectionServiceAndDaoTest` | 1 | DB seeding, evaluation, user isolation (`findByIdForOwner`), review metadata, search filters |

---

## 10. Troubleshooting

- **Port `8081` (or `8080`) already in use**: Pass `-Djetty.http.port=8090` to `mvn jetty:run`, or update `<jetty.http.port>` in `pom.xml`.
- **Upgrading from an older `~/frauddb2.mv.db`**: Delete `C:\Users\<you>\frauddb2.mv.db` before starting if you want the fresh 60 demo transactions seeded automatically.
- **HTTP 403 "Invalid or expired security token"**: Ensure cookies are enabled and refresh the page before submitting POST forms (session timeout is 30 minutes).
- **Deploying to Tomcat 9 fails with `NoClassDefFoundError: jakarta/servlet/...`**: Upgrade to **Apache Tomcat 10.1.x** or use `mvn jetty:run`.

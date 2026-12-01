# DetectX — Full Completion Plan (Backend, Frontend, UI/UX)

*Built from the code in DetectX-main.zip · Java 17, Servlets/JSP, H2, Weka · Prepared 1 December 2026*

## 0. Read this first

This plan does three things: it shows exactly what your code does today, it lists what to build to reach a top-scoring submission, and it gives a build sheet for every endpoint (backend, frontend, UI/UX, validation, tests) so nothing is vague.

Two honest notes:

- **I don't have your official marking rubric.** Section 2 maps the work to what fraud-detection hackathon projects are usually judged on (functionality, ML, security, UI/UX, code quality, documentation, demo). If you paste the real rubric or problem statement, the plan can be re-weighted.
- **I read every file but could not build or run the project here** (my sandbox can't reach Maven Central). I'm not claiming it compiles today, so Phase 0 starts with `mvn clean package`.

How to use it: follow the phases in Section 10 in order. Sections 6 and 7 are your build checklist; tick each endpoint's “Done when” line.

## 1. Where the project stands today

### 1.1 What exists, and which file does it

| Feature | Done by | How it works now |
| --- | --- | --- |
| Startup | `AppListener` (@WebListener) | Initializes the DB, trains the model once, stores `dao`, `model`, `detector` in the ServletContext |
| Database | `Database.java` | H2 file DB at `~/frauddb2`; tables `transactions` and `settings`; seeds thresholds CHECK=30, REVIEW=60 |
| Login | `AuthServlet` (/login) | Two hard-coded accounts; role picked from a dropdown; session stores only `role` |
| Access control | `RoleServlet.require()` | Each servlet checks the session role, else redirects to /login |
| Analyze transaction | `UserServlet` (/user POST) | Reads form, validates, calls `DetectionService.evaluate`, saves with `TransactionDao.save`, redirects `?saved=1` |
| Scoring | `DetectionService` | ML probability x 100, raised to rule floors (amount >= 50,000 gives 35; high-risk location 30; unverified payment 20; 3+ transactions in an hour 30), then mapped to APPROVED / CHECK / REVIEW using the thresholds |
| ML | `MlFraudModel` | Weka RandomForest (80 trees, depth 8, seed 42) trained from `training-transactions.csv` on 4 features: amount, high-risk location, unverified payment, recent count |
| Admin | `AdminServlet` (/admin) | KPI counts, latest 200 flagged transactions, save thresholds, mark reviewed with a note, “retrain” |
| UI | `login.jsp`, `user.jsp`, `admin.jsp`, `style.css` | Navy/blue theme, status pills, responsive grid (breakpoint 850px), `esc()` helper for output escaping |

The skeleton is sound: clean layering (servlet, service, DAO, DB) and a working rules + ML hybrid. What's missing is depth, polish and safety.

### 1.2 Gaps and bugs found in your code

| # | Problem | Where | Fixed in |
| --- | --- | --- | --- |
| G1 | Every user sees every customer's transactions; the history query has no user filter | `UserServlet.doGet` calls `dao.list(100,false)` | Phase 3 |
| G2 | Customer ID is typed freely and the session stores only a role, so nothing ties a transaction to the logged-in person | `UserServlet`, `AuthServlet` | Phase 1 |
| G3 | Hard-coded credentials, no hashing, no user table, credentials printed on the login page, role is a client-submitted form field instead of a property of the account | `AuthServlet`, `login.jsp` | Phase 1 |
| G4 | No CSRF tokens; logout is a GET (a link can trigger it); login reuses the pre-login session (JSPs create one by default) so the session ID isn't regenerated; no timeout set | all POST forms, `LogoutServlet`, `AuthServlet` | Phase 1 |
| G5 | The `error` attribute is printed raw in `login.jsp` and `user.jsp` (other fields do use `esc()`) | those two JSPs | Phase 1 |
| G6 | Model trains on only 18 rows, and “Retrain” reloads the same file, so the button changes nothing and no accuracy figure is ever shown | `training-transactions.csv`, `AdminServlet` retrain | Phase 2 |
| G7 | Reason can contradict the decision: unverified-payment floor is 20, below CHECK (30), so the reason says “requires verification” while the transaction may be APPROVED; “Elevated amount” adds a reason but no score | `DetectionService` | Phase 2 |
| G8 | Location is free text matched on the words “high-risk” / “unknown”; the placeholder tells users to type “high-risk” | `DetectionService`, `user.jsp` | Phase 2 |
| G9 | Weak validation: no maximum amount (DECIMAL(14,2) overflow becomes HTTP 500), payment method not whitelisted server-side, bad numbers show a raw Java message, form values are lost after an error, admin errors use a bare `sendError(400)` | `UserServlet`, `AdminServlet` | Phase 3 and 4 |
| G10 | A review has no outcome (fraud or legitimate), reviewer or timestamp, so it can't feed the model or be audited | `transactions` table, `AdminServlet` | Phase 4 |
| G11 | Admin sees only flagged items, newest 200, with no search, filter, pagination, charts or export | `AdminServlet`, `admin.jsp` | Phase 4 |
| G12 | No custom error pages; `web.xml` only sets a welcome file, so errors show Tomcat's stack-trace page | `web.xml` | Phase 1 |
| G13 | New DB connection per query, no indexes, and `count(String where)` concatenates SQL (safe today because only constants are passed, but you will be asked about it in a viva) | `Database`, `TransactionDao` | Phase 2 |
| G14 | No automated tests; README is a personal setup note rather than a submission README; no architecture or ER diagram, no API doc | repo root | Phase 5 |
| G15 | JSPs are reachable directly (/admin.jsp, /user.jsp) without passing through a servlet; they crash with a NullPointerException (HTTP 500) because the request attributes are missing | `webapp/*.jsp` | Phase 1 |

## 2. What “full marks” requires

### 2.1 Assumed scoring map

| Criterion | What evaluators usually look for | How this plan delivers it | Sections |
| --- | --- | --- | --- |
| Working end-to-end functionality | User submits, system scores, admin reviews, no errors | Fix G1 to G9, add result page and case workflow | 6 |
| AI/ML integration | A real model, explained, with measurable quality | Bigger dataset, cross-validation metrics, retraining from reviewed cases, explainable reasons | 5 |
| Backend design | Clear layers, validation, sensible schema | Filter-based auth, DAO/service split, new schema, JSON endpoint | 3, 4, 6 |
| Frontend and UI/UX | Clean, consistent, responsive, accessible, good feedback | Design system, risk meter, charts, empty/error/success states | 7 |
| Security | Authentication, authorization, input handling | PBKDF2, CSRF, session hardening, escaping, headers | 8 |
| Code quality and testing | Readable code, tests, no obvious bugs | RuleEngine extraction, JUnit tests, manual test matrix | 9 |
| Documentation | Easy to run, architecture explained | README, diagrams, API doc | 11 |
| Demo and presentation | Confident, honest, clear story | 5-minute script, viva Q&A | 12, 13 |
| Honesty about limits | Realistic claims | Synthetic data disclosed everywhere | 5, 11 |

### 2.2 Priority tiers

- **P0 (must):** fixes G1 to G12 and G15, result page, case detail with outcome, real model metrics, submission README.
- **P1 (should):** charts, filters and pagination, CSV export, registration, JUnit tests, audit log, extra ML features.
- **P2 (nice):** audit page, next/prev case navigation, dark mode, admin-editable location list.

Rule: finish all P0, then P1, before touching P2. A polished smaller scope scores better than a half-built larger one.

## 3. Architecture and “what is done by what”

### 3.1 Layers

```
Browser: JSP pages + style.css + app.js + Chart.js
   |  HTTP (form POST, GET, one JSON GET)
   v
Filters: SecurityHeadersFilter -> AuthFilter (login + role) -> CsrfFilter
   v
Controllers (servlets): AuthServlet, RegisterServlet, LogoutServlet, UserServlet, ResultServlet,
                        AdminServlet, CasesServlet, CaseServlet, ModelServlet,
                        ExportServlet, StatsApiServlet, AuditServlet
   v
Services: DetectionService (orchestrates) -> RuleEngine (rules) + MlFraudModel (Weka)
          ModelEvaluator, PasswordHasher
   v
DAOs: UserDao, TransactionDao, SettingsDao, LocationDao, AuditDao, ModelRunDao
   v
H2 database (file: ~/frauddb2)
```

### 3.2 Responsibility map

| Concern | Done by | Technology |
| --- | --- | --- |
| Page rendering | JSPs under `/WEB-INF/views` (login, register, user, result, admin, cases, case, model, audit, error) | JSP + JSTL (`c:out` for escaping) |
| Look and feel | `style.css` | Plain CSS variables, grid, media queries |
| Client behaviour (confirm dialogs, live threshold preview, dismissible alerts, password show/hide, double-submit guard) | `js/app.js` | Vanilla JS, no framework |
| Charts | `js/chart.umd.min.js` + `js/admin-charts.js` | Chart.js 4.x, file bundled in the WAR so it works offline |
| Who is logged in | `AuthFilter` + session attributes `userId`, `username`, `role`, `customerId` | Servlet Filter, `HttpSession` |
| Passwords | `PasswordHasher` | PBKDF2WithHmacSHA256 from the JDK, no extra library |
| CSRF protection | `CsrfFilter` + hidden `_csrf` field | Random per-session token |
| Input validation | `Validator` (static helper used by every servlet) | Plain Java, whitelist checks |
| Fraud scoring | `DetectionService` using `RuleEngine` + `MlFraudModel` | Rules + Weka RandomForest |
| Model quality | `ModelEvaluator` | Weka `Evaluation`, 10-fold cross-validation |
| Persistence | DAOs | JDBC `PreparedStatement`, H2 |
| Schema and seed data | `Database.initialize()` | `CREATE TABLE IF NOT EXISTS`, `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` |
| Thresholds | `SettingsDao` | `settings` table |
| Audit trail | `AuditDao` | `audit_log` table |
| Errors | `web.xml` error-page entries + `error.jsp` | Servlet container |
| Build and run | `pom.xml`, WAR, Tomcat 10.1 | Maven |

### 3.3 Target package layout

```
in.guvi.fraud
  AppListener
  db/       Database
  model/    Transaction, User, ModelRun, AuditEntry
  dao/      TransactionDao, UserDao, SettingsDao, LocationDao, AuditDao, ModelRunDao
  service/  DetectionService, RuleEngine, MlFraudModel, ModelEvaluator, PasswordHasher
  web/      the servlets listed in 3.1
  web/filter/  AuthFilter, CsrfFilter, SecurityHeadersFilter
  util/     Validator, Csrf, Flash
webapp/WEB-INF/views/*.jsp    (moved here so they can't be opened directly)
webapp/js/app.js, admin-charts.js, chart.umd.min.js
```

### 3.4 Example request lifecycle: submitting a transaction

1. The browser POSTs the form to `/user` including the hidden `_csrf` field.
2. `CsrfFilter` checks the token; `AuthFilter` checks the session has role `user`.
3. `UserServlet` validates input with `Validator`, and takes `customerId` and `userId` from the **session**, never from the form.
4. `DetectionService.evaluate` counts the customer's transactions in the last hour (`TransactionDao.recent`), builds the features, asks `MlFraudModel` for the fraud probability, asks `RuleEngine` for rule floors and reasons, reads thresholds from `SettingsDao`, then sets score, decision and explanation.
5. `TransactionDao.save` inserts the row and returns the new id; `AuditDao` logs `TX_SUBMITTED`.
6. The servlet redirects to `/user/result?id=<id>` (Post/Redirect/Get, so a browser refresh can't resubmit).
7. `ResultServlet` loads the row only if it belongs to this user and forwards to `result.jsp`.

## 4. Database design

Existing tables stay; changes are additive. `Database.initialize()` currently uses only `CREATE TABLE IF NOT EXISTS`, so an existing `~/frauddb2` file will not receive new columns. Add the `ALTER TABLE ... IF NOT EXISTS` statements below, and for a clean demo delete `~/frauddb2.mv.db` before the first run.

```sql
-- NEW TABLES
CREATE TABLE IF NOT EXISTS users(
  id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
  username VARCHAR(40) UNIQUE NOT NULL,
  full_name VARCHAR(80),
  password_hash VARCHAR(200) NOT NULL,   -- iterations:salt:hash (Base64)
  role VARCHAR(10) NOT NULL,             -- 'user' or 'admin'
  customer_id VARCHAR(80),               -- the customer this user owns (role user only)
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);

CREATE TABLE IF NOT EXISTS locations(
  name VARCHAR(100) PRIMARY KEY,
  risk_tier VARCHAR(10) NOT NULL);       -- 'NORMAL' or 'HIGH'

CREATE TABLE IF NOT EXISTS audit_log(
  id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
  actor VARCHAR(40), action VARCHAR(40), detail VARCHAR(500),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);

CREATE TABLE IF NOT EXISTS model_runs(
  id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
  trained_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, trained_by VARCHAR(40),
  seed_rows INT, feedback_rows INT,
  accuracy DOUBLE, fraud_precision DOUBLE, fraud_recall DOUBLE, fraud_f1 DOUBLE, auc DOUBLE,
  tp INT, fp INT, tn INT, fn INT);

-- ADDITIVE CHANGES TO transactions
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS user_id BIGINT;
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS recent_count INT;      -- feature value at scoring time
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS ml_probability DOUBLE; -- ML part kept separately
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS review_outcome VARCHAR(12); -- 'FRAUD', 'LEGITIMATE' or NULL
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS reviewed_by VARCHAR(40);
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS reviewed_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_tx_customer_time ON transactions(customer_id, created_at);
CREATE INDEX IF NOT EXISTS idx_tx_decision ON transactions(decision);
CREATE INDEX IF NOT EXISTS idx_tx_created ON transactions(created_at);
```

The `settings` table is unchanged (keys `check` and `review`). If you adopt the P1 ML features in Section 5, add matching nullable columns (`amount_ratio`, `night`, `new_location`) in the same way.

**Seed data created at first startup (in code, not in SQL files):**

- Users, only if the `users` table is empty: `user` / `user123` (customer `CUST-1001`) and `admin` / `admin123`. Passwords are hashed by `PasswordHasher` at seed time, so no hash is stored in source.
- Locations: Delhi, Mumbai, Bengaluru, Chennai, Kolkata, Hyderabad, Pune, Greater Noida as NORMAL; “Unknown / VPN” and “High-risk region (demo)” as HIGH.
- Demo transactions: about 60 rows spread over the last 14 days (a small `DemoDataSeeder`, runs only when `transactions` is empty) so the admin charts are not blank during your demo.

**Relationships:** one `users` row to many `transactions` (via `user_id`); `transactions.location` matches `locations.name` by value (a soft link, kept simple on purpose).

# Architecture Document – Computer Repair Order Management System (Phase III)

**Author:** Jaroslav Vilkevič, PRIf-24/2 · **Course:** Program Systems Design · **Version:** Phase III (final SaaS solution), December 2026

> Parts marked ✏️ must be completed by the author after running the tests on his own computer.

---

## 1. Purpose and scope

The system helps small computer repair companies manage repair orders. Its main module, **"Repair Process and Decision Management"** (designed in Phase I), decides whether an action on an order is allowed: which fault and part can be chosen, whether a part is compatible and in stock, and when the status may change.

Phase II delivered a working desktop prototype (JavaFX) with two client organizations. Phase III turns it into a **SaaS service**:

- a **REST API** that several organizations use at the same time over the network;
- **login** with passwords and signed tokens, and **permission checks on the server**;
- **per-organization settings** that change how the rules behave for that organization only;
- a **stateless** server, **configuration through environment variables**, and a **container** started with one command.

The main module itself was not rewritten. The API is a thin layer that calls the same `RepairOrderService` the desktop program uses.

---

## 2. Architecture overview

```mermaid
flowchart TB
    subgraph clients["Clients"]
        PM["Postman / any HTTP client<br/>(SaaS client)"]
        FX["JavaFX desktop program<br/>(Phase II client, local)"]
    end

    subgraph container["Docker container – Spring Boot, stateless"]
        AI["AuthInterceptor<br/>checks token, loads user from DB"]
        CT["Controllers<br/>Auth · Order · Customer · Settings"]
        EH["ApiExceptionHandler<br/>exception → 400/401/403/404/409"]
        PR["RepairSystemProvider<br/>new connection + services per request"]

        subgraph main["MAIN MODULE (service package)"]
            S["RepairOrderService"]
            G["AccessGuard<br/>role + organization"]
            R["StatusTransitionRules<br/>transition table"]
            K["PartCompatibilityChecker"]
        end

        RI["Repository interfaces"]
        J["JDBC repositories<br/>every query filtered by organization_id"]
    end

    DB[("SQLite file<br/>Docker volume /data")]

    PM -- "JSON + Authorization: Bearer token" --> AI
    AI --> CT
    CT --> PR
    PR --> S
    CT -. "exceptions" .-> EH
    FX -- "direct calls (AppContext)" --> S
    S --> G
    S --> R
    S --> K
    S --> RI
    J -. "implements" .-> RI
    J --> DB
```

**Layers and the direction of dependencies:** client → API (HTTP only) → main module (business rules only) → repository interfaces ← JDBC implementations → SQLite. The main module does not know about HTTP, JSON, JavaFX or SQL. Both clients use the same rules, so a rule can never be skipped by choosing a different client.

---

## 3. Components and code locations

All paths are under `src/main/java/com/repairshop/`.

| Component | Responsibility | Where in the code |
|---|---|---|
| **RepairOrderService** (main module) | Every action of the repair process: select fault, confirm part, add/finish work, record inspection, change status, publish, organization settings | `service/RepairOrderService.java` – e.g. `changeStatus()`, `confirmPart()`, `updateSettings()` |
| **StatusTransitionRules** | Table of allowed status transitions; each transition has one condition | `service/StatusTransitionRules.java` – constructor (the table), `check()`, `canComplete()` |
| **OrderFacts** | The facts the rules need, including the organization's setting | `service/OrderFacts.java` – `finalInspectionRequired()` |
| **AccessGuard** | Role checks and loading orders only within the user's organization | `service/AccessGuard.java` – `requireEmployee()`, `loadOrderForEmployee()`, `loadOrderForCustomer()` |
| **PartCompatibilityChecker** | RAM type / storage interface compatibility | `service/PartCompatibilityChecker.java` |
| **PasswordHasher** | Salted PBKDF2 password hashes | `service/PasswordHasher.java` – `hash()`, `matches()` |
| **Repository interfaces** | What data the main module needs (dependency inversion) | `repository/*.java`, e.g. `OrganizationSettingsRepository` |
| **JDBC repositories** | SQL for each repository; every query uses `organization_id` | `infrastructure/Jdbc*Repository.java` |
| **RepairSystem** | The only place where the main module is built and connected to a database (used by desktop, API and tests) | `infrastructure/RepairSystem.java` – `create()` |
| **DatabaseInitializer** | Creates tables, upgrades a Phase II database file, loads sample data | `infrastructure/DatabaseInitializer.java` – `initialize()`, `upgradeOlderDatabase()` |
| **RepairSystemProvider** | Opens a new database connection for each request and closes it afterwards (stateless) | `api/RepairSystemProvider.java` – `call()` |
| **TokenService** | Creates and verifies signed login tokens (JWT, HMAC-SHA256, secret from `JWT_SECRET`) | `api/security/TokenService.java` – `createToken()`, `verify()` |
| **AuthInterceptor** | Before every `/api/**` request: check token, load the user **from the database**, reject with 401 | `api/security/AuthInterceptor.java` – `preHandle()` |
| **LoginService** | Checks username and password | `api/security/LoginService.java` – `login()` |
| **Controllers** | Translate HTTP ↔ method calls; no business rules | `api/web/OrderController.java`, `CustomerController.java`, `SettingsController.java`, `AuthController.java` |
| **ApiExceptionHandler** | Maps the main module's exceptions to HTTP status codes with a JSON body | `api/web/ApiExceptionHandler.java` |
| **Desktop UI** (Phase II) | JavaFX screens | `ui/*.java`, `App.java` |
| **Database schema and sample data** | Tables, two organizations, demo users and orders | `src/main/resources/db/schema.sql`, `seed.sql` |
| **Configuration** | Environment variables → program settings | `src/main/resources/application.properties`, `.env.example` |
| **Deployment** | Container image and one-command start | `Dockerfile`, `docker-compose.yml` |

---

## 4. Tracing one user action

**Action:** Anna (employee of FixIT Repairs) asks to complete order 106.
Request: `PUT /api/orders/106/status` with body `{"status":"COMPLETED"}` and her token.

```mermaid
sequenceDiagram
    participant C as Postman (Anna)
    participant I as AuthInterceptor
    participant O as OrderController
    participant P as RepairSystemProvider
    participant S as RepairOrderService
    participant G as AccessGuard
    participant R as StatusTransitionRules
    participant D as SQLite

    C->>I: PUT /api/orders/106/status + Bearer token
    I->>I: TokenService.verify(token) → user id 1
    I->>D: load user 1 (role EMPLOYEE, organization 1)
    I->>O: request + current user
    O->>P: call(service → changeStatus(anna, 106, COMPLETED))
    P->>D: open a new connection
    P->>S: changeStatus(...)
    S->>G: loadOrderForEmployee(anna, 106)
    G->>D: SELECT ... WHERE organization_id = 1 AND id = 106
    S->>D: fault, repair work, settings of organization 1
    S->>R: check(UNDER_REPAIR → COMPLETED, facts)
    R-->>S: BusinessRuleException ("your organization requires a final inspection ...")
    S-->>O: exception (nothing was saved)
    O-->>C: 409 Conflict + JSON message (ApiExceptionHandler)
    P->>D: close the connection
```

Step by step, with the code:

1. **`AuthInterceptor.preHandle()`** reads `Authorization: Bearer …`. `TokenService.verify()` checks the signature and expiry and returns the user id. The user is then **loaded from the database**, so the role and organization are the current ones, not values written by the client. Without a valid token the request stops here with **401**.
2. **`OrderController.changeStatus()`** checks that the body contains `status` (else **400**) and calls the main module through **`RepairSystemProvider.call()`**, which opens a new database connection for this request only.
3. **`RepairOrderService.changeStatus()`** asks **`AccessGuard.loadOrderForEmployee()`** for the order. A customer gets **403** here; an order of another organization is not found by the SQL query (`WHERE organization_id = ?`), so the answer is **404**.
4. The service collects the facts: the fault, the repair work, the inspection result and **the organization's setting** (`OrganizationSettingsRepository.find(1)` → `finalInspectionRequired = true`). They go into an **`OrderFacts`** record.
5. **`StatusTransitionRules.check()`** looks up the transition *Under Repair → Completed* in the table and runs its condition **`canComplete()`**. Because `OrderFacts.finalInspectionRequired()` is true and no inspection is recorded, it throws a `BusinessRuleException`.
6. Nothing was written: the status is only saved (`orders.update()`) **after** all checks pass. **`ApiExceptionHandler.ruleBroken()`** turns the exception into **409** with the explanation.

The same request by Ben for PC Doctor's order 202 (same state, setting off) passes the same steps and the order becomes *Completed* (**200**). After Anna records the inspection (`PUT /api/orders/106/inspection {"passed":true}`), her request also succeeds.

---

## 5. Phase III design decision: rules that depend on the organization

**Problem.** In a SaaS system each client organization works a little differently. FixIT Repairs wants a final inspection before *every* order is completed; PC Doctor only for faults that require it (the Phase I rule). One organization's choice must not affect the other.

**Decision.** The rule engine stays shared, but it receives **the organization's settings as data**:

- the setting is stored per organization (`organizations.final_inspection_required`), read through the new **`OrganizationSettingsRepository`**;
- `RepairOrderService.changeStatus()` loads the settings of **the order's organization** (which is always the logged-in user's organization) and puts them into **`OrderFacts`**;
- `OrderFacts.finalInspectionRequired()` combines both rules: *the fault requires it OR the organization requires it*; `StatusTransitionRules.canComplete()` uses that one method;
- an employee changes only **his own** organization's setting: `updateSettings()` takes the organization id from the logged-in user, never from the request.

**Alternatives considered.**

| Alternative | Why it was not chosen |
|---|---|
| `if (organizationId == 1)` inside the rules | Hard-coded clients; every new client would need a code change |
| A separate rules class per organization (subclasses) | Duplicates the whole transition table; does not scale to many clients |
| Check the setting in the controller | The desktop client would skip it; business rules would leak into the API layer |
| Settings kept in server memory | Breaks statelessness; a second server instance would not see the change |

**Why it is good design (OOP / SOLID).**

- **Single Responsibility:** controllers only translate HTTP; `RepairOrderService` runs the process; `StatusTransitionRules` only decides transitions; `AccessGuard` only checks access; `TokenService` only handles tokens.
- **Open/Closed:** the transition table maps each `(from, to)` pair to a `TransitionCondition`. New transitions or conditions are added as new table entries; `check()` and the service do not change. The organization setting extended `canComplete()` through `OrderFacts` without changing any other condition.
- **Dependency Inversion:** `RepairOrderService` depends on repository **interfaces** (`OrderRepository`, `OrganizationSettingsRepository`, …). The JDBC classes implement them, and `RepairSystem.create()` connects them. This is why the tests can replace a repository (e.g. a failing one in `ReliabilityTest`) without changing the service.
- **Encapsulation / immutability:** `OrderFacts`, `OrganizationSettings`, `User` and the API DTOs are Java records (immutable). The password hash lives in a separate `UserCredentials` record, so it is never passed around with the user or sent to a client.

---

## 6. Where I would change it, and how I would test it

**Changing a status rule** (most likely change). Example: "an order waiting for parts can go back to *Awaiting Repair* if the customer cancels the part order".

- **Where:** one line in the constructor of `service/StatusTransitionRules.java`:
  `allow(AWAITING_PARTS, AWAITING_REPAIR, facts -> Optional.empty());`
- **Nothing else changes:** not the service, not the API, not the database.
- **Test:** a new test in `RepairOrderServiceTest`: put order 102 into *Awaiting Parts*, request *Awaiting Repair*, check the new status; plus a check that *Awaiting Parts → Completed* is still rejected. All existing tests must still pass unchanged.

**Adding a new organization setting** (e.g. "parts above a price need manager approval"):

- **Where:** a field in `model/OrganizationSettings`, a column in `schema.sql` (+ `upgradeOlderDatabase()`), the two SQL statements in `JdbcOrganizationSettingsRepository`, a field in `OrderFacts`, and the condition that uses it.
- **Test:** like `settingOfOneOrganizationDoesNotAffectTheOther` in `ApiSecurityTest`: two orders in the same state in two organizations, the setting on in one only → different results; and a check that changing one organization's setting does not change the other's.

**Measured changeability (second quality attribute, bonus).** ✏️ *Result of the live exercise: the rule above was added by changing __ line(s) in __ production file(s); __ new test(s); all __ existing tests passed unchanged. (Fill in after doing it; see the guide.)*

---

## 7. Quality attribute: reliability

**Requirement (from Phase I).** The system must stay correct when users make mistakes or something fails: **an action that breaks a rule is rejected with an explanation and leaves the stored data exactly as it was.** No half-saved orders, no lost stock, no wrong status.

**How the design supports it.**

| Tactic | Where |
|---|---|
| Check first, write last: every action runs all checks before the first write | `RepairOrderService` (every public method), `StatusTransitionRules.check()` |
| One entry point: both clients and all API endpoints go through the same main module | `RepairSystem.create()`; controllers contain no rules |
| Transactions: reserving stock and saving the order succeed or fail together | `confirmPart()` → `JdbcTransactionRunner.inTransaction()` |
| Explicit, typed errors: each rejection is an exception with a user-safe message | `BusinessRuleException`, `AccessDeniedException`, `OrderNotFoundException` |
| Atomic stock update that cannot go below zero | `JdbcPartRepository.reserveOne()` (`UPDATE … WHERE stock > 0`) |
| Concurrent requests wait instead of failing | `PRAGMA busy_timeout = 5000` in `Database` |

**Test method (reproducible).** `src/test/java/com/repairshop/quality/ReliabilityTest.java`

1. For each scenario a **fresh database** with the sample data is created.
2. The test copies the content of **all eight tables** (a "snapshot").
3. It runs **one invalid action**, then takes the snapshot again and compares.
4. A **positive control** (`snapshotNoticesAChange`) runs a valid action and checks that the snapshot does change, so the comparison cannot pass by accident.

**21 scenarios:** 3 role violations, 5 isolation violations (other organization, other customer, nonexistent order), 4 part errors (out of stock, incompatible, wrong category, unknown fault), 4 status-rule violations (incl. the Phase III organization setting), 4 invalid inputs, and **1 simulated database failure in the middle of a transaction** (the order cannot be saved after the stock was already reduced).

**Success criteria (target).**

| Metric | Target |
|---|---|
| Scenarios rejected with the expected kind of error | 100% (21/21) |
| Scenarios where all tables are unchanged afterwards | 100% (21/21) |
| Positive control detects a change | yes |

**How to run:** `mvn test -Dtest=ReliabilityTest` → the table is printed and written to `target/qa/reliability-report.txt`.

**Actual results vs target:** ✏️ recorded in [`QA_RESULTS.md`](QA_RESULTS.md) (date, machine, numbers, report copy).

---

## 8. SaaS operation and deployment

### 8.1 Authentication (who are you?)

- `POST /api/auth/login` checks the username and password (`LoginService`). Passwords are stored only as **salted PBKDF2-HMAC-SHA256 hashes** (120 000 iterations, `PasswordHasher`). A wrong username and a wrong password give the same answer and take about the same time.
- On success the server returns a **JWT** signed with HMAC-SHA256 using `JWT_SECRET`; it contains only the user id, issuer and expiry (default 60 min).
- Every other request sends `Authorization: Bearer <token>`. `AuthInterceptor` verifies the signature and expiry (**401** otherwise).

### 8.2 Authorization (what may you do?) – on the server

- The role is checked **in the main module**, not in the client: `AccessGuard.requireEmployee()` / `requireCustomer()` → `AccessDeniedException` → **403**.
- Example: `PUT /api/orders/102/status` – customer John → **403**, employee Anna → **200** (`ApiSecurityTest.employeeMayChangeStatusButCustomerMayNot`).

### 8.3 Tenant isolation – the organization comes from the login

- The user's role and organization are loaded **from the database** by the id in the signed token (`AuthInterceptor.preHandle()`). No endpoint accepts an organization id; if a client sends one, it is ignored (`ApiSecurityTest.settingIsChangedOnlyForOwnOrganizationEvenIfAnotherIdIsSent`).
- Every repository query includes `WHERE organization_id = ?` with the logged-in user's organization, so another organization's order is never even loaded.
- Another organization's order gives **404**, the same as a nonexistent order, so a user cannot find out that it exists.

### 8.4 Tenant settings

- `finalInspectionRequired` per organization (FixIT on, PC Doctor off). `GET/PUT /api/settings` always works on the caller's **own** organization; customers get **403**.
- Effect: orders 106 (FixIT) and 202 (PC Doctor) are in the same state; completing 106 → **409**, completing 202 → **200** (`ApiSecurityTest.settingOfOneOrganizationDoesNotAffectTheOther`).

### 8.5 Stateless API

- No HTTP session, no user or order data kept in the server's memory between requests.
- Who the caller is comes from the **token** in each request; everything else comes from the **database**, read fresh in each request.
- `RepairSystemProvider` opens a **new database connection per request** and closes it at the end; the services are created per request too.
- Consequence: restarting the container loses nothing (tokens stay valid until they expire, because they are checked with the secret, not looked up in memory), and more API instances could serve the same data. *Limitation:* SQLite is a single file, so in production several instances would need a shared database server (e.g. PostgreSQL); only the JDBC layer would change.

### 8.6 Configuration through environment variables

| Variable | Purpose | Default |
|---|---|---|
| `JWT_SECRET` | Token signing secret (≥ 32 characters). **No default** – the server refuses to start without it (`TokenService` constructor) | – |
| `JWT_TTL_MINUTES` | Token lifetime | 60 |
| `REPAIR_DB_PATH` | SQLite file | `repair-shop.db` (container: `/data/repair-shop.db`) |
| `API_PORT` | Port on the host (docker-compose) | 8080 |
| `SERVER_PORT` | Port inside the program | 8080 |

The mapping is in `application.properties`; Docker reads the values from `.env` (`.env.example` is the committed template; `.env` itself is in `.gitignore`).

### 8.7 Deployment (containers)

- **`Dockerfile`**, two stages: (1) `maven:3.9-eclipse-temurin-21` builds the jar; (2) `eclipse-temurin:21-jre` runs it as a non-root user. Nothing but Docker is needed on the machine.
- **`docker-compose.yml`**: one service `api`, port `${API_PORT}:8080`, the SQLite file in the named volume `repair-data` (data survives restarts and rebuilds), `restart: unless-stopped`.
- **One command:** `docker compose up --build` (README section 1). Reset demo data: `docker compose down -v`.
- On first start `DatabaseInitializer` creates the tables and sample data; a database file from Phase II is upgraded automatically (missing columns are added).

### 8.8 Error answers

| Code | Cause | Source |
|---|---|---|
| 400 | Malformed request | `BadRequestException`, unreadable JSON, wrong parameter type |
| 401 | Missing/invalid/expired token, wrong password | `AuthInterceptor`, `LoginFailedException` |
| 403 | Role not allowed | `AccessDeniedException` |
| 404 | Order not found or not visible to this user | `OrderNotFoundException` |
| 409 | Business rule rejected the action | `BusinessRuleException` |
| 500 | Unexpected error (details only in the server log) | catch-all in `ApiExceptionHandler` |

---

## 9. Tests

| Test class | Tests | Purpose |
|---|---|---|
| `RepairOrderServiceTest` | 10 | Main module: normal, conflict and error scenarios (Phase II) |
| `TenantIsolationTest` | 5 | Organization and customer isolation in the main module (Phase II) |
| `quality/ReliabilityTest` | 2 | Quality attribute: 21 rejected actions leave the data unchanged + control |
| `api/ApiSecurityTest` | 12 | SaaS over HTTP: 401, 403 vs 200, cross-tenant 404, tenant setting effect, settings isolation, 400 |
| **Total** | **29** | `mvn test` |

---

## 10. Changes since Phase I and Phase II

| Area | Phase I (design) | Phase II (prototype) | Phase III (final) |
|---|---|---|---|
| Client | JavaFX desktop | JavaFX desktop | **REST API** (Spring Boot) + desktop kept |
| Login | Planned roles | User chosen from a list, no password | **Username + password (PBKDF2 hash), JWT token** |
| Where the organization comes from | Planned `organization_id` | Selected user | **Signed token → user loaded from DB** |
| Organization rules | One rule set for all | One rule set for all | **Per-organization setting** (`finalInspectionRequired`) |
| Object creation | – | `AppContext` | **`RepairSystem.create()`** shared by desktop, API and tests |
| Server state | – | One long-lived connection | **Stateless:** connection and services per request |
| Configuration | – | `REPAIR_DB_PATH` | **All settings from environment variables**, `.env` |
| Deployment | – | `mvn javafx:run` | **Docker image + docker compose, one command** |
| Quality attribute | Reliability chosen | Supported by design | **Measured** by `ReliabilityTest` (21 scenarios, target 100%) |
| Tests | Scenarios described | 15 tests | **29 tests** |
| Fix | – | `DatabaseInitializer.isEmpty()` read a result without `next()` (worked only because the SQLite driver is lenient) | Corrected |

What stayed the same on purpose: the main module's rules, the status transition table, the database tables (only new columns were added), and the Phase II tests (two expected order lists were updated because two demo orders were added).

---

## 11. Limitations and possible next steps

- SQLite limits the service to one machine; a shared database server would allow several instances.
- A token stays valid until it expires (no logout list); a short lifetime limits the risk.
- The container serves plain HTTP; in a real deployment it would sit behind HTTPS (reverse proxy or cloud load balancer).
- No limit on login attempts yet.
- Users and organizations are created only through sample data; there is no administration API.

---

## 12. Use of AI

✏️ *Complete honestly; the assignment allows AI if it is declared and understood.*

| Tool | Phase | What it was used for | What I checked or changed myself |
|---|---|---|---|
| ChatGPT | Phase I | ✏️ *e.g. ideas for the design document / wording* | ✏️ |
| Claude (Anthropic) | Phase II | Generated the prototype code (main module, JDBC, JavaFX UI, tests) and the README from my Phase I design; explained the code | Ran the tests and the program myself, ✏️ … |
| Claude (Anthropic) | Phase III | Generated the REST API, login/tokens, the organization setting, Docker files, the reliability test, the Postman collection and drafts of this document and the README; explained the design | ✏️ Ran `mvn test` and `docker compose up`, ran the Postman collection, recorded the QA results, did the changeability exercise myself, … |

No AI feature is part of the system itself.

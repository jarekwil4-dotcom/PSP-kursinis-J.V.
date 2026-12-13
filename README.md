# Computer Repair Order Management System – Final SaaS Solution (Phase III)

A system for small computer repair companies. Employees manage repair orders: they select a fault from a catalog, choose a replacement part (the system checks **compatibility** and **stock**), record repair work and request **status changes**, which are only allowed when the rules are met. Customers can only view the information published for their own orders.

Phase III turns the Phase II prototype into a **multi-tenant SaaS service**: a REST API with login, server-side permission checks, per-organization settings, a stateless design and a one-command container start. The JavaFX desktop program from Phase II still works and uses the same main module.

- **Architecture document:** [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)
- **Quality attribute test (reliability):** see [section 5](#5-run-the-tests) – one command, results in `target/qa/reliability-report.txt`, recorded results in [`docs/QA_RESULTS.md`](docs/QA_RESULTS.md)
- **Demo:** Postman collection in [`postman/`](postman/), see [section 7](#7-demo-with-postman)

---

## 1. Quick start (one command)

Requires only **Docker Desktop** (running).

```bash
docker compose up --build
```

The first time, create the configuration file first (it holds the secret and is not committed to git):

```bash
copy .env.example .env        # Windows cmd   (PowerShell: Copy-Item .env.example .env, macOS/Linux: cp .env.example .env)
```

The API answers on **http://localhost:8080**. The first build downloads Maven and the libraries, so it takes a few minutes; later starts are fast. The database is created with the sample data on first start and kept in the Docker volume `repair-data`.

| Task | Command |
|---|---|
| Start (and rebuild after code changes) | `docker compose up --build` |
| Stop | `Ctrl+C`, then `docker compose down` |
| **Reset the sample data** (e.g. before a demo) | `docker compose down -v`, then `docker compose up --build` |

---

## 2. Required tools

| Tool | Version | Needed for |
|---|---|---|
| Docker Desktop | 4.x (Docker Compose v2) | Running the API with one command |
| JDK | **21** (e.g. Eclipse Temurin 21) | Running without Docker, IntelliJ, the desktop program |
| Maven | 3.9 or newer (or the one built into IntelliJ) | Building and testing without Docker |
| Postman | Any recent version | Demonstrating the API |
| IntelliJ IDEA | Any recent version | Optional |

Libraries (downloaded automatically by Maven, defined in `pom.xml`):

| Library | Version | Purpose |
|---|---|---|
| Spring Boot (`spring-boot-starter-web`) | 3.4.1 | REST API (Phase III) |
| java-jwt (`com.auth0`) | 4.4.0 | Signed login tokens (Phase III) |
| JavaFX (`javafx-controls`) | 21.0.5 | Desktop user interface (Phase II) |
| SQLite JDBC (`sqlite-jdbc`) | 3.47.1.0 | Database |
| JUnit Jupiter, Spring Boot Test (MockMvc) | managed by Spring Boot 3.4.1 | Automated tests |

Passwords are hashed with PBKDF2 (HMAC-SHA256), which is built into Java, so no extra library is needed.

## 3. Configuration

All configuration comes from **environment variables**. With Docker they are read from the `.env` file (template: `.env.example`).

| Variable | Meaning | Default |
|---|---|---|
| `JWT_SECRET` | Secret for signing login tokens, at least 32 characters. **Required:** the API refuses to start without it. | none |
| `API_PORT` | Port on your computer (Docker only) | `8080` |
| `JWT_TTL_MINUTES` | How long a login token is valid | `60` |
| `REPAIR_DB_PATH` | Location of the SQLite file | `repair-shop.db` (Docker: `/data/repair-shop.db` in the volume) |
| `SERVER_PORT` | Port inside the program (without Docker) | `8080` |

The values are mapped in `src/main/resources/application.properties`. Nothing secret is written in the code.

## 4. Run without Docker

**REST API** (needs `JWT_SECRET`):

```bash
# Windows PowerShell
$env:JWT_SECRET="replace-this-with-a-long-random-text-0123456789"; mvn spring-boot:run
# Windows cmd
set JWT_SECRET=replace-this-with-a-long-random-text-0123456789 && mvn spring-boot:run
```

In IntelliJ: open `src/main/java/com/repairshop/api/RepairApiApplication.java`, click the green arrow once (it stops because the secret is missing), then **Run → Edit Configurations → RepairApiApplication → Environment variables** → `JWT_SECRET=replace-this-with-a-long-random-text-0123456789` → Run again.

**Desktop program (Phase II):** `mvn javafx:run`, or run `src/main/java/com/repairshop/Launcher.java`. It uses the file `repair-shop.db` in the project folder. If that file was created by the Phase II version, click **"Reset demo data"** on the login screen once to get the Phase III sample data.

## 5. Run the tests

```bash
mvn test
```

In IntelliJ: Maven tool window → **Lifecycle** → **test**, or right-click `src/test/java` → **Run 'All Tests'**.

Expected result: **29 tests, 0 failures** (see [section 12](#12-automated-tests)).

**Quality attribute test (reliability)**, on its own:

```bash
mvn test -Dtest=ReliabilityTest
```

It runs 21 invalid actions, each on a fresh database, and checks that every one is rejected with the expected error **and leaves all tables unchanged**. Target: 100% / 100%. The results table is printed and saved to `target/qa/reliability-report.txt`. Details: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md#7-quality-attribute-reliability), recorded results: [`docs/QA_RESULTS.md`](docs/QA_RESULTS.md).

---

## 6. REST API

Every address except login needs the header `Authorization: Bearer <token>`. The organization is **always taken from the logged-in user**; no request contains an organization id (if one is sent, it is ignored).

| Method | Address | Who | Body (JSON) | Does |
|---|---|---|---|---|
| POST | `/api/auth/login` | anyone | `{"username":"anna","password":"demo123"}` | Returns a token |
| GET | `/api/me` | logged in | – | Who am I (role, organization) |
| GET | `/api/orders` | employee | – | Orders of my organization |
| GET | `/api/orders/{id}` | employee | – | One order with details |
| PUT | `/api/orders/{id}/fault` | employee | `{"faultId":1}` | Select a fault |
| PUT | `/api/orders/{id}/part` | employee | `{"partId":1}` | Confirm a part (checks compatibility and stock) |
| POST | `/api/orders/{id}/works` | employee | `{"description":"Replace RAM"}` | Add repair work |
| POST | `/api/orders/{id}/works/{workId}/done` | employee | – | Mark work as done |
| PUT | `/api/orders/{id}/inspection` | employee | `{"passed":true}` | Record the final inspection |
| PUT | `/api/orders/{id}/status` | employee | `{"status":"COMPLETED"}` | Request a status change |
| POST | `/api/orders/{id}/publish` | employee | `{"note":"Ready for pickup"}` | Publish information for the customer |
| GET | `/api/faults`, `/api/parts` | employee | – | Fault catalog, my organization's parts |
| GET / PUT | `/api/settings` | employee | `{"finalInspectionRequired":true}` | My organization's settings |
| GET | `/api/my-orders`, `/api/my-orders/{id}` | customer | – | My own published orders |

Status names: `AWAITING_REPAIR`, `UNDER_REPAIR`, `AWAITING_PARTS`, `COMPLETED`.

Errors always have a JSON body `{"status":..,"error":..,"message":..,"path":..}`:

| Code | When |
|---|---|
| 400 | Malformed request (missing field, unknown status, not a number) |
| 401 | Not logged in, invalid or expired token, wrong password |
| 403 | The role may not do this (e.g. a customer changing a status) |
| 404 | The order does not exist **or belongs to another organization/customer** (the same answer, so nobody learns that it exists) |
| 409 | A business rule rejected the action (the message says which) |

## 7. Demo with Postman

1. Start the API with fresh data: `docker compose down -v`, then `docker compose up --build`.
2. Postman → **Import** → choose `postman/RepairOrderAPI.postman_collection.json`.
3. Open the collection and **Run** it (27 requests, all tests should pass), or click the requests one by one. The folders follow the order of the defense: **1** login, **2** role allowed/denied, **3** tenant isolation, **4** tenant setting, **5** bad input.
4. The requests change data. Reset (step 1) before running the collection again.

Step-by-step demo notes: [`postman/DEMO.md`](postman/DEMO.md).

---

## 8. Sample data

Two clients (repair companies), each with its own customers, computers, parts, orders and **settings**.

### Organizations and their setting

| Organization | `finalInspectionRequired` | Effect |
|---|---|---|
| FixIT Repairs (1) | **on** | Every order needs a passed final inspection before *Completed* |
| PC Doctor (2) | off | Only orders whose fault requires it need an inspection |

### Users (password for all: `demo123`)

| Username | Name | Organization | Role |
|---|---|---|---|
| `anna` | Anna | FixIT Repairs | Employee |
| `ben` | Ben | PC Doctor | Employee |
| `john` | John Smith (customer 1) | FixIT Repairs | Customer – owns orders 101–104 and 106 |
| `maria` | Maria Garcia (customer 2) | PC Doctor | Customer – owns orders 201 and 202 |
| `lukas` | Lukas Weber (customer 3) | FixIT Repairs | Customer – owns order 105 |

Passwords are stored only as salted hashes (`users.password_hash`).

### Orders

| Order | Company | Computer (RAM / storage) | Fault | Status | Purpose in the demo |
|---|---|---|---|---|---|
| 101 | FixIT | Dell OptiPlex 7070 (DDR4 / SATA) | Faulty RAM module | Awaiting Repair | Main scenario (compatible part in stock); published for John |
| 102 | FixIT | Lenovo ThinkPad T14 (DDR5 / NVMe) | Faulty RAM module | Awaiting Repair | Part out of stock (conflict) |
| 103 | FixIT | HP ProDesk 400 (DDR4 / SATA) | Faulty RAM module | Awaiting Repair | Incompatible part (error) |
| 104 | FixIT | Asus VivoBook 15 (DDR4 / NVMe) | Overheating | Under Repair | Completion with unfinished work (conflict) |
| 105 | FixIT | MSI Modern 14 (DDR5 / NVMe) | OS does not boot | Awaiting Repair | Belongs to another customer (Lukas) |
| **106** | FixIT | Lenovo IdeaPad 3 (DDR4 / NVMe) | OS does not boot | Under Repair, work done | **Tenant setting:** completion rejected (FixIT requires an inspection) |
| 201 | PC Doctor | Acer Aspire 5 (DDR5 / NVMe) | Failed SSD | Awaiting Repair | Belongs to the other company (isolation) |
| **202** | PC Doctor | HP Pavilion 15 (DDR4 / NVMe) | OS does not boot | Under Repair, work done | **Tenant setting:** same state as 106, completion allowed |

### Parts stock

| Part | Company | Type | Stock |
|---|---|---|---|
| Kingston 8GB DDR4 | FixIT | RAM, DDR4 | 2 |
| Kingston 16GB DDR5 | FixIT | RAM, DDR5 | **0** |
| Samsung 870 EVO 500GB SATA | FixIT | Storage, SATA | 3 |
| Samsung 980 1TB NVMe | FixIT | Storage, NVMe | 1 |
| Thermal paste | FixIT | General | 10 |
| Crucial 16GB DDR5 | PC Doctor | RAM, DDR5 | 4 |
| WD Blue 1TB NVMe | PC Doctor | Storage, NVMe | 2 |

### Fault catalog (shared by both companies)

| Fault | Part needed | Final inspection required |
|---|---|---|
| Faulty RAM module | RAM | Yes |
| Failed SSD | Storage | Yes |
| Overheating (dust, thermal paste) | No | No |
| Operating system does not boot | No | No |

---

## 9. Desktop demonstration (Phase II)

The desktop program is the Phase II client and still chooses the user from a list (no password). Password login, tokens and the organization setting switch are part of the REST API.

Start the app with `mvn javafx:run`. Green messages mean success; red messages mean the system rejected the action and **nothing was changed**.

### A. Main scenario (log in as **Anna**)

1. Click **Order 101** in the list.
2. Section 2: choose **Kingston 8GB DDR4** → **Confirm part**. Result: part confirmed, stock goes from 2 to 1, status is still *Awaiting Repair*.
3. Section 5: choose **Under Repair** → **Request status change**. Result: status changed.
4. Section 3: type `Replace RAM module` → **Add work**. Select it in the list → **Mark selected work as done**.
5. Section 5: choose **Completed** → **Request status change**. Result: **rejected**, because the mandatory final inspection has not been recorded.
6. Section 4: **Final inspection passed**. Then request **Completed** again. Result: status changed to *Completed*.
7. Section 6: type `Your computer is ready for pickup.` → **Publish for customer**.

### B. Error and conflict cases (as **Anna**)

| Order | Action | Expected red message |
|---|---|---|
| 103 | Confirm part **Kingston 16GB DDR5** | Part is incompatible: it is DDR5, but the computer uses DDR4 RAM |
| 102 | Confirm part **Kingston 16GB DDR5** | Not enough stock (0 units). The order can be moved to "Awaiting Parts" |
| 102 | Then request status **Awaiting Parts** | (Green) allowed, because the required part is missing |
| 104 | Request status **Completed** | 1 planned repair work item is not finished |
| 105 | Request status **Completed** | Changing from "Awaiting Repair" to "Completed" is not allowed |

### C. Client data separation

1. As **Anna** (FixIT), type `201` in **Order ID** (top right) → **Open order by ID**. Result: *"Order 201 was not found."* The order list and parts list only show FixIT data.
2. **Log out**, log in as **Ben** (PC Doctor). Only orders 201 and 202 and PC Doctor's parts are visible.
3. **Log out**, log in as **John Smith (customer 1)**. Only order 101 is listed (read-only, with the published information). Opening `201` (other company) or `105` (other customer) gives *"Order … was not found."*

### D. Automated tests

Run `mvn test` and show that all tests pass.

---

## 10. Business rules (main module)

**Fault selection:** only faults from the catalog can be selected. The fault can't be changed after a part has been confirmed.

**Part selection:** a part is confirmed only if:
1. a fault has been selected,
2. the part is in the user's own company's catalog,
3. its type matches the type the fault needs (e.g. a RAM fault needs a RAM part),
4. it is compatible with the computer (RAM type, storage interface),
5. at least 1 unit is in stock.

When confirmed, one unit is taken from stock (in the same database transaction as saving the order). Confirming a part never changes the status.

**Status changes:** only when an employee requests one. Allowed transitions:

| From | To | Condition |
|---|---|---|
| Awaiting Repair | Under Repair | A fault is selected; if the fault needs a part, it has been confirmed |
| Awaiting Repair | Awaiting Parts | The fault needs a part and it has not been confirmed (unavailable or out of stock) |
| Under Repair | Awaiting Parts | Same as above |
| Awaiting Parts | Under Repair | The required part has now been confirmed |
| Under Repair | Completed | At least one repair work item, all finished; if the fault requires it, the final inspection passed |

Every other transition is rejected, and the previous status is kept.

**Organization setting (Phase III):** if the logged-in user's organization has `finalInspectionRequired` switched on, *Under Repair → Completed* also needs a passed final inspection for **every** order, not only for faults that require one. The setting of one organization never affects another.

**Permissions:** only employees can view or change orders in full and change their organization's settings. Customers can only see published information about their own orders. All checks run on the server, in the main module.

---

## 11. Project structure

```
src/main/java/com/repairshop/
├── Launcher.java, App.java       Desktop program start (Phase II)
├── ui/                           JavaFX screens: only input and output, no business rules
├── api/                          REST API (Phase III): thin layer over the main module
│   ├── RepairApiApplication      Spring Boot start
│   ├── RepairSystemProvider      New database connection + services for every request (stateless)
│   ├── security/                 TokenService (JWT), AuthInterceptor (checks every request), LoginService
│   ├── web/                      Controllers (orders, customer view, settings, login), ApiExceptionHandler
│   └── dto/                      JSON request and response bodies
├── service/                      MAIN MODULE: all business rules, no UI, HTTP or SQL
│   ├── RepairOrderService        The repair process and organization settings
│   ├── StatusTransitionRules     The status transition table and its conditions
│   ├── OrderFacts                Facts the rules need, incl. the organization's setting
│   ├── PartCompatibilityChecker  Compatibility of a part with the computer
│   ├── AccessGuard               Role and organization checks
│   └── PasswordHasher            Salted PBKDF2 password hashes
├── repository/                   Interfaces: what data the service needs
├── infrastructure/               SQLite/JDBC implementations, database setup and upgrade,
│                                 RepairSystem (builds the objects; used by desktop, API and tests)
└── model/                        Order, Part, Fault, User, OrganizationSettings, ...
src/main/resources/               db/schema.sql, db/seed.sql, application.properties
src/test/java/com/repairshop/     Automated tests (service, isolation, api/, quality/)
Dockerfile, docker-compose.yml, .env.example    Containers and configuration
postman/                          Postman collection and demo notes
docs/                             Architecture document, QA results
```

Design details, the diagram and the reasons for each decision: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

---

## 12. Automated tests

Service and isolation tests use a fresh in-memory SQLite database with the sample data. The API tests start the whole Spring application and send real HTTP requests through MockMvc (database file `target/api-test.db`, reset before every test).

### Main module (Phase II, `RepairOrderServiceTest`, `TenantIsolationTest`) – 15 tests

| Test | Type | What it proves |
|---|---|---|
| `compatiblePartInStockIsConfirmed` | Normal | Order 101: part saved, stock 2 → 1, status unchanged |
| `partOutOfStockIsRejected` | Conflict | Order 102: rejected with "Not enough stock"; no part saved, status and stock unchanged |
| `outOfStockOrderCanWaitForParts` | Conflict | Order 102 can move to *Awaiting Parts* |
| `incompatiblePartIsRejected` | Error | Order 103 (DDR4) rejects a DDR5 module; nothing saved |
| `unfinishedRepairCannotBeCompleted` | Conflict | Order 104 stays *Under Repair* when *Completed* is requested |
| `transitionNotInTableIsRejected` | Error | *Awaiting Repair → Completed* is rejected |
| `nonexistentOrderIsRejected` | Error | Order 999: "Order 999 was not found." |
| `unknownFaultIsRejected` | Error | A fault outside the catalog can't be selected |
| `customerCannotChangeStatus` | Permissions | A customer cannot change their order's status |
| `fullRepairScenario` | Normal | Order 101 from *Awaiting Repair* to *Completed*; completion is rejected until the inspection has passed |
| `employeeCannotReadOtherOrganizationsOrder` | **Isolation** | FixIT employee cannot read PC Doctor's order 201 |
| `employeeCannotModifyOtherOrganizationsOrder` | **Isolation** | FixIT employee cannot change order 201 in any way; it stays exactly as before |
| `employeeCannotUseOtherOrganizationsPart` | **Isolation** | FixIT cannot use PC Doctor's stock; stock unchanged |
| `orderListsOnlyContainOwnOrganization` | **Isolation** | Each company only sees its own orders |
| `customerCannotOpenOtherCustomersOrders` | **Isolation** | A customer cannot open another company's or another customer's order |


### Quality attribute (`quality/ReliabilityTest`) – 2 tests

| Test | What it proves |
|---|---|
| `rejectedActionsLeaveTheDataUnchanged` | 21 invalid actions (roles, other organizations, parts, status rules, input, a database failure in the middle of a transaction): all rejected with the expected error, all tables unchanged. Writes `target/qa/reliability-report.txt` |
| `snapshotNoticesAChange` | Control: a valid action does change the snapshot, so the comparison really works |

### SaaS / REST API (`api/ApiSecurityTest`) – 12 tests

| Test | What it proves |
|---|---|
| `requestWithoutTokenIsRejected` | 401 without a token |
| `forgedTokenIsRejected` | 401 if the token's signature does not match |
| `wrongPasswordIsRejected` | 401 for a wrong password |
| `organizationComesFromTheLogin` | Ben's organization (2) comes from his login |
| `employeeSeesOnlyOwnOrganizationsOrders` | FixIT's list has no PC Doctor orders |
| `otherOrganizationsOrderIsNotFound` | 404 for reading or changing another organization's order; the order stays unchanged |
| `employeeMayChangeStatusButCustomerMayNot` | Same request: customer 403, employee 200 |
| `customerSeesOnlyOwnPublishedOrders` | Customer: employee list 403, own list only order 101 |
| `settingOfOneOrganizationDoesNotAffectTheOther` | Same order state: FixIT 409 (setting on), PC Doctor 200 (setting off) |
| `settingIsChangedOnlyForOwnOrganizationEvenIfAnotherIdIsSent` | An organization id in the body is ignored; changing one organization's setting leaves the other's as it was |
| `customerCannotChangeSettings` | 403 |
| `malformedRequestsGet400` | Unknown status, missing field, non-numeric id → 400 |

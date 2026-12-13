# Demo script for the defense (Postman)

**Before the defense**
1. Docker Desktop running → in the project folder: `docker compose down -v` then `docker compose up --build`. Wait for `Started RepairApiApplication`.
2. Postman: the collection `Repair Order System API (Phase III)` is imported.
3. IntelliJ open with the project, so you can show the code.
4. Optional: run `mvn test` once beforehand, so the result is ready to show.

Demo users (password `demo123`): **anna** = employee FixIT (org 1), **ben** = employee PC Doctor (org 2), **john** = customer of FixIT.

---

## 1. Login (folder 1)

| Request | Expected | Say |
|---|---|---|
| Login as anna / ben / john | 200 + token | "The password is checked against a salted hash. The server returns a signed token; Postman saves it and sends it as `Authorization: Bearer`." |
| Wrong password | 401 | |
| No token | 401 | "Every `/api/**` address except login goes through `AuthInterceptor`." |
| Who am I (Ben) | 200, `organizationId: 2` | "**The organization comes from the login**: the token holds only the user id, the server loads the user from the database." |

Code to show: `api/security/AuthInterceptor.java` → `preHandle()`, `api/security/TokenService.java`.

## 2. Role allowed vs denied (folder 2)

| Request | Expected | Say |
|---|---|---|
| John changes a status | **403** | "The check is on the server, in the main module: `AccessGuard.requireEmployee()`." |
| Anna changes the same status | **200** | "Same request, different role." |
| John opens the employee list | 403 | |
| John's own orders | 200, only 101 | "Customers only see their own published orders." |

## 3. Tenant isolation (folder 3)

| Request | Expected | Say |
|---|---|---|
| Anna lists orders | no 201/202 | "Every SQL query has `WHERE organization_id = ?` with the logged-in user's organization." |
| Anna opens 201 | **404** | "404, not 403, so she can't even find out the order exists." |
| Anna completes 202 | **404** | |
| Ben checks 202 | still UNDER_REPAIR | "Nothing was changed." |

## 4. Tenant setting (folder 4)

| Request | Expected | Say |
|---|---|---|
| Anna / Ben read settings | FixIT `true`, PC Doctor `false` | |
| Anna completes 106 | **409** + reason | "106 and 202 are in exactly the same state. FixIT requires an inspection for every order..." |
| Ben completes 202 | **200** | "...PC Doctor doesn't. Same code, different result per organization." |
| Anna records the inspection, completes 106 | 200, 200 | |
| Ben turns his setting ON, sending `organizationId: 1` | 200, `organizationId: 2` | "The id in the body is ignored. The organization always comes from the login." |
| Anna turns FixIT's OFF → Ben still ON | false / true | "One organization's setting never affects the other." |

Code to show: `service/OrderFacts.java` → `finalInspectionRequired()`, `service/StatusTransitionRules.java` → `canComplete()`, `RepairOrderService.changeStatus()` (loads the settings).

## 5. Bad input (folder 5)

400 for an unknown status, a missing field, a non-numeric id. Code: `api/web/ApiExceptionHandler.java`.

## 6. Quality attribute test

```bash
mvn test -Dtest=ReliabilityTest
```

Show the printed table: 21 scenarios, all rejected, all tables unchanged, **target 100% met**. Explain: snapshot of all tables before and after; scenario 21 simulates a database failure halfway through confirming a part and the transaction rolls back. Code: `src/test/java/com/repairshop/quality/ReliabilityTest.java`.

## 7. Stateless + configuration (if asked)

- "No session; each request carries its token and opens its own database connection (`RepairSystemProvider.call()`). Restarting the container doesn't log anyone out."
- "All configuration is environment variables: `.env` → `docker-compose.yml` → `application.properties`. Without `JWT_SECRET` the server refuses to start."
- Proof: stop and start with `docker compose restart`, send a request with the same token → still 200.

## After the demo

To run the collection again: `docker compose down -v`, then `docker compose up --build`.

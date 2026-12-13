# Quality attribute results – Reliability

Requirement, method and success criteria: [`ARCHITECTURE.md`, section 7](ARCHITECTURE.md#7-quality-attribute-reliability).

## How to reproduce

```bash
IntelliJ: Run 'All Tests' 
```

The results table is printed in the console and saved to `target/qa/reliability-report.txt`.

## Recorded run

| | |
|---|---|
| Date | 2026-12-13 |
| Computer / OS | Windows 11 Pro |
| Java version (`java -version`) | 21.0.2 |
| Command | `mvn test -Dtest=ReliabilityTest` |

| Metric | Target | Actual | Met? |
|---|---|---|---|
| Invalid actions rejected with the expected error | 100% (21/21) | 21/21 (100%) | yes |
| Tables unchanged after each rejection | 100% (21/21) | 21/21 (100%) | yes |
| Positive control (`snapshotNoticesAChange`) passes | yes | yes | yes |

### Report (copied from `target/qa/reliability-report.txt`)

```
RELIABILITY TEST REPORT (2026-12-13T20:26:04)
Requirement: a rejected action leaves the stored data unchanged.

 1. [PASS] Customer changes an order status
    expected: AccessDeniedException, got: AccessDeniedException: Only employees can manage repair orders.
    data unchanged: yes
 2. [PASS] Customer changes the organization's settings
    expected: AccessDeniedException, got: AccessDeniedException: Only employees can manage repair orders.
    data unchanged: yes
 3. [PASS] Customer publishes information on an order
    expected: AccessDeniedException, got: AccessDeniedException: Only employees can manage repair orders.
    data unchanged: yes
 4. [PASS] Employee of PC Doctor changes a FixIT order's status
    expected: OrderNotFoundException, got: OrderNotFoundException: Order 101 was not found.
    data unchanged: yes
 5. [PASS] Employee of PC Doctor confirms a part on a FixIT order
    expected: OrderNotFoundException, got: OrderNotFoundException: Order 101 was not found.
    data unchanged: yes
 6. [PASS] FixIT employee uses a part of PC Doctor's stock
    expected: BusinessRuleException, got: BusinessRuleException: Part 6 is not in your parts catalog.
    data unchanged: yes
 7. [PASS] Customer opens another customer's order
    expected: OrderNotFoundException, got: OrderNotFoundException: Order 101 was not found.
    data unchanged: yes
 8. [PASS] Action on an order that does not exist
    expected: OrderNotFoundException, got: OrderNotFoundException: Order 999 was not found.
    data unchanged: yes
 9. [PASS] Part is out of stock (order 102)
    expected: BusinessRuleException, got: BusinessRuleException: Not enough stock: "Kingston 16GB DDR5" has 0 unit(s) left. The order can be moved to "Awaiting Parts".
    data unchanged: yes
10. [PASS] Part is not compatible: DDR5 in a DDR4 computer (order 103)
    expected: BusinessRuleException, got: BusinessRuleException: Part "Kingston 16GB DDR5" is incompatible: it is DDR5, but the computer uses DDR4 RAM.
    data unchanged: yes
11. [PASS] Part of the wrong category for the fault
    expected: BusinessRuleException, got: BusinessRuleException: The fault "Faulty RAM module" needs a RAM part, but "Samsung 870 EVO 500GB SATA" is a STORAGE part.
    data unchanged: yes
12. [PASS] Fault that is not in the catalog
    expected: BusinessRuleException, got: BusinessRuleException: Fault 99 is not in the fault catalog.
    data unchanged: yes
13. [PASS] Status jump not in the transition table
    expected: BusinessRuleException, got: BusinessRuleException: Changing the status from "Awaiting Repair" to "Completed" is not allowed.
    data unchanged: yes
14. [PASS] Start repair before the required part is confirmed
    expected: BusinessRuleException, got: BusinessRuleException: Cannot change the status from "Awaiting Repair" to "Under Repair": the required part has not been confirmed as compatible and in stock.
    data unchanged: yes
15. [PASS] Complete with unfinished repair work (order 104)
    expected: BusinessRuleException, got: BusinessRuleException: Cannot change the status from "Under Repair" to "Completed": 1 planned repair work item(s) are not finished.
    data unchanged: yes
16. [PASS] Complete without the inspection the organization requires (106)
    expected: BusinessRuleException, got: BusinessRuleException: Cannot change the status from "Under Repair" to "Completed": your organization requires a final inspection for every order, and it has not been recorded.
    data unchanged: yes
17. [PASS] Empty repair work description
    expected: BusinessRuleException, got: BusinessRuleException: The repair work description cannot be empty.
    data unchanged: yes
18. [PASS] Mark another order's repair work as done
    expected: BusinessRuleException, got: BusinessRuleException: Repair work 3 does not belong to order 104.
    data unchanged: yes
19. [PASS] Record a final inspection while the order is not under repair
    expected: BusinessRuleException, got: BusinessRuleException: The final inspection can only be recorded while the order is "Under Repair".
    data unchanged: yes
20. [PASS] Publish an empty note to the customer
    expected: BusinessRuleException, got: BusinessRuleException: The published information cannot be empty.
    data unchanged: yes
21. [PASS] Database error halfway through confirming a part (rollback)
    expected: DataAccessException, got: DataAccessException: Simulated failure while saving order 101
    data unchanged: yes

Rejected with the expected error: 21/21 (100%), target 100%
Data unchanged after rejection:   21/21 (100%), target 100%
RESULT: TARGET MET (21/21 scenarios passed)
```

## Full test suite

| Command | Expected | Actual |
|---|---|---|
| `mvn test` | 29 tests, 0 failures | 29 tests, 0 failures |

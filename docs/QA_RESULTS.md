# Quality attribute results – Reliability

Requirement, method and success criteria: [`ARCHITECTURE.md`, section 7](ARCHITECTURE.md#7-quality-attribute-reliability).

## How to reproduce

```bash
mvn test -Dtest=ReliabilityTest
```

The results table is printed in the console and saved to `target/qa/reliability-report.txt`.

## Recorded run

✏️ *Fill in after running the test on your own computer, and paste the report below.*

| | |
|---|---|
| Date | ✏️ |
| Computer / OS | ✏️ e.g. Windows 11, laptop |
| Java version (`java -version`) | ✏️ |
| Command | `mvn test -Dtest=ReliabilityTest` |

| Metric | Target | Actual | Met? |
|---|---|---|---|
| Invalid actions rejected with the expected error | 100% (21/21) | ✏️ | ✏️ |
| Tables unchanged after each rejection | 100% (21/21) | ✏️ | ✏️ |
| Positive control (`snapshotNoticesAChange`) passes | yes | ✏️ | ✏️ |

### Report (copied from `target/qa/reliability-report.txt`)

```
✏️ paste here
```

## Full test suite

| Command | Expected | Actual |
|---|---|---|
| `mvn test` | 29 tests, 0 failures | ✏️ |

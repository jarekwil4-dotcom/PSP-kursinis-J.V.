package com.repairshop.quality;

import com.repairshop.infrastructure.AppContext;
import com.repairshop.infrastructure.Database;
import com.repairshop.infrastructure.JdbcCustomerRepository;
import com.repairshop.infrastructure.JdbcFaultRepository;
import com.repairshop.infrastructure.JdbcOrderRepository;
import com.repairshop.infrastructure.JdbcOrganizationSettingsRepository;
import com.repairshop.infrastructure.JdbcPartRepository;
import com.repairshop.infrastructure.JdbcRepairWorkRepository;
import com.repairshop.infrastructure.JdbcTransactionRunner;
import com.repairshop.model.OrderStatus;
import com.repairshop.model.RepairOrder;
import com.repairshop.model.User;
import com.repairshop.repository.DataAccessException;
import com.repairshop.service.AccessDeniedException;
import com.repairshop.service.BusinessRuleException;
import com.repairshop.service.OrderNotFoundException;
import com.repairshop.service.PartCompatibilityChecker;
import com.repairshop.service.RepairOrderService;
import com.repairshop.service.StatusTransitionRules;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * QUALITY ATTRIBUTE: RELIABILITY (chosen in Phase I).
 * <p>
 * Requirement: "an action that breaks a rule is rejected with an explanation, and it leaves
 * the stored data exactly as it was" (no half-saved orders, no lost stock, no wrong status).
 * <p>
 * How it is measured: each scenario below gets a fresh database with the sample data.
 * The test copies the content of ALL tables, runs one invalid action, then compares again.
 * <p>
 * Success criteria (target): 100% of the scenarios are rejected with the expected kind of error,
 * and in 100% of them the data is unchanged. A positive control checks that the comparison
 * really notices a change, so the test cannot pass by accident.
 * <p>
 * Run: {@code mvn test -Dtest=ReliabilityTest}. The results table is printed and written to
 * {@code target/qa/reliability-report.txt}.
 */
class ReliabilityTest {

    private static final List<String> TABLES = List.of(
            "organizations", "users", "customers", "computers", "faults", "parts", "orders", "repair_work");

    private static final User ANNA = user(1);
    private static final User BEN = user(2);
    private static final User JOHN = user(3);
    private static final User LUKAS = user(5);

    private record Scenario(String name, Class<? extends Exception> expected, Consumer<RepairOrderService> action) {
    }

    private record Result(Scenario scenario, String outcome, boolean rejectedCorrectly, boolean dataUnchanged) {
        boolean passed() {
            return rejectedCorrectly && dataUnchanged;
        }
    }

    private static List<Scenario> scenarios() {
        return List.of(
                // Roles
                new Scenario("Customer changes an order status", AccessDeniedException.class,
                        s -> s.changeStatus(JOHN, 101, OrderStatus.UNDER_REPAIR)),
                new Scenario("Customer changes the organization's settings", AccessDeniedException.class,
                        s -> s.updateSettings(JOHN, false)),
                new Scenario("Customer publishes information on an order", AccessDeniedException.class,
                        s -> s.publishForCustomer(JOHN, 101, "Done")),
                // Tenant and customer isolation
                new Scenario("Employee of PC Doctor changes a FixIT order's status", OrderNotFoundException.class,
                        s -> s.changeStatus(BEN, 101, OrderStatus.UNDER_REPAIR)),
                new Scenario("Employee of PC Doctor confirms a part on a FixIT order", OrderNotFoundException.class,
                        s -> s.confirmPart(BEN, 101, 6)),
                new Scenario("FixIT employee uses a part of PC Doctor's stock", BusinessRuleException.class,
                        s -> s.confirmPart(ANNA, 101, 6)),
                new Scenario("Customer opens another customer's order", OrderNotFoundException.class,
                        s -> s.getPublishedOrder(LUKAS, 101)),
                new Scenario("Action on an order that does not exist", OrderNotFoundException.class,
                        s -> s.changeStatus(ANNA, 999, OrderStatus.UNDER_REPAIR)),
                // Parts (Phase I scenarios 102 and 103)
                new Scenario("Part is out of stock (order 102)", BusinessRuleException.class,
                        s -> s.confirmPart(ANNA, 102, 2)),
                new Scenario("Part is not compatible: DDR5 in a DDR4 computer (order 103)", BusinessRuleException.class,
                        s -> s.confirmPart(ANNA, 103, 2)),
                new Scenario("Part of the wrong category for the fault", BusinessRuleException.class,
                        s -> s.confirmPart(ANNA, 101, 3)),
                new Scenario("Fault that is not in the catalog", BusinessRuleException.class,
                        s -> s.selectFault(ANNA, 102, 99)),
                // Status rules (Phase I scenario 104 + Phase III tenant setting)
                new Scenario("Status jump not in the transition table", BusinessRuleException.class,
                        s -> s.changeStatus(ANNA, 101, OrderStatus.COMPLETED)),
                new Scenario("Start repair before the required part is confirmed", BusinessRuleException.class,
                        s -> s.changeStatus(ANNA, 101, OrderStatus.UNDER_REPAIR)),
                new Scenario("Complete with unfinished repair work (order 104)", BusinessRuleException.class,
                        s -> s.changeStatus(ANNA, 104, OrderStatus.COMPLETED)),
                new Scenario("Complete without the inspection the organization requires (106)", BusinessRuleException.class,
                        s -> s.changeStatus(ANNA, 106, OrderStatus.COMPLETED)),
                // Input
                new Scenario("Empty repair work description", BusinessRuleException.class,
                        s -> s.addRepairWork(ANNA, 104, "   ")),
                new Scenario("Mark another order's repair work as done", BusinessRuleException.class,
                        s -> s.markWorkDone(ANNA, 104, workIdOfOrder106())),
                new Scenario("Record a final inspection while the order is not under repair", BusinessRuleException.class,
                        s -> s.recordFinalInspection(ANNA, 101, true)),
                new Scenario("Publish an empty note to the customer", BusinessRuleException.class,
                        s -> s.publishForCustomer(ANNA, 102, ""))
        );
    }

    @Test
    void rejectedActionsLeaveTheDataUnchanged() throws IOException {
        List<Result> results = new ArrayList<>();
        for (Scenario scenario : scenarios()) {
            try (AppContext app = new AppContext(Database.inMemory())) {
                results.add(run(scenario, app.database(), app.service()));
            }
        }
        results.add(databaseFailureInTheMiddleOfATransaction());

        String report = report(results);
        System.out.println(report);
        Path file = Path.of("target", "qa", "reliability-report.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, report);

        long passed = results.stream().filter(Result::passed).count();
        assertEquals(results.size(), passed, "Every scenario must be rejected and leave the data unchanged");
    }

    /** Positive control: a VALID action must change the snapshot, otherwise the comparison proves nothing. */
    @Test
    void snapshotNoticesAChange() {
        try (AppContext app = new AppContext(Database.inMemory())) {
            String before = snapshot(app.database());
            app.service().confirmPart(ANNA, 101, 1);
            assertNotEquals(before, snapshot(app.database()));
        }
    }

    private static Result run(Scenario scenario, Database database, RepairOrderService service) {
        String before = snapshot(database);
        String outcome;
        boolean rejectedCorrectly;
        try {
            scenario.action().accept(service);
            outcome = "ACCEPTED (should have been rejected)";
            rejectedCorrectly = false;
        } catch (Exception e) {
            outcome = e.getClass().getSimpleName() + ": " + e.getMessage();
            rejectedCorrectly = scenario.expected().isInstance(e);
        }
        boolean unchanged = before.equals(snapshot(database));
        return new Result(scenario, outcome, rejectedCorrectly, unchanged);
    }

    /**
     * The database fails AFTER the part's stock was reduced but BEFORE the order was saved.
     * The transaction must undo the stock change, so no part is "lost".
     */
    private static Result databaseFailureInTheMiddleOfATransaction() {
        Scenario scenario = new Scenario("Database error halfway through confirming a part (rollback)",
                DataAccessException.class, null);
        try (AppContext app = new AppContext(Database.inMemory())) {
            Database database = app.database();
            JdbcOrderRepository failingOrders = new JdbcOrderRepository(database) {
                @Override
                public void update(RepairOrder order) {
                    throw new DataAccessException("Simulated failure while saving order " + order.getId(),
                            new SQLException("simulated"));
                }
            };
            RepairOrderService service = new RepairOrderService(failingOrders, new JdbcPartRepository(database),
                    new JdbcFaultRepository(database), new JdbcCustomerRepository(database),
                    new JdbcRepairWorkRepository(database), new JdbcTransactionRunner(database),
                    new JdbcOrganizationSettingsRepository(database), new StatusTransitionRules(),
                    new PartCompatibilityChecker());
            Scenario withAction = new Scenario(scenario.name(), scenario.expected(),
                    s -> s.confirmPart(ANNA, 101, 1)); // a valid part with stock 2
            return run(withAction, database, service);
        }
    }

    /** The content of every table as text, row by row, in a fixed order. */
    private static String snapshot(Database database) {
        StringBuilder text = new StringBuilder();
        try (Statement statement = database.connection().createStatement()) {
            for (String table : TABLES) {
                text.append("## ").append(table).append('\n');
                try (ResultSet rows = statement.executeQuery("SELECT * FROM " + table + " ORDER BY 1")) {
                    ResultSetMetaData columns = rows.getMetaData();
                    while (rows.next()) {
                        for (int i = 1; i <= columns.getColumnCount(); i++) {
                            text.append(rows.getString(i)).append('|');
                        }
                        text.append('\n');
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read the database", e);
        }
        return text.toString();
    }

    private static String report(List<Result> results) {
        long rejected = results.stream().filter(Result::rejectedCorrectly).count();
        long unchanged = results.stream().filter(Result::dataUnchanged).count();
        long passed = results.stream().filter(Result::passed).count();
        StringBuilder text = new StringBuilder();
        text.append("RELIABILITY TEST REPORT (").append(LocalDateTime.now().withNano(0)).append(")\n");
        text.append("Requirement: a rejected action leaves the stored data unchanged.\n\n");
        int number = 1;
        for (Result r : results) {
            text.append(String.format("%2d. [%s] %s%n", number++, r.passed() ? "PASS" : "FAIL", r.scenario().name()));
            text.append(String.format("    expected: %s, got: %s%n", r.scenario().expected().getSimpleName(), r.outcome()));
            text.append(String.format("    data unchanged: %s%n", r.dataUnchanged() ? "yes" : "NO"));
        }
        int total = results.size();
        text.append('\n');
        text.append(String.format("Rejected with the expected error: %d/%d (%.0f%%), target 100%%%n", rejected, total, 100.0 * rejected / total));
        text.append(String.format("Data unchanged after rejection:   %d/%d (%.0f%%), target 100%%%n", unchanged, total, 100.0 * unchanged / total));
        text.append(String.format("RESULT: %s (%d/%d scenarios passed)%n", passed == total ? "TARGET MET" : "TARGET NOT MET", passed, total));
        return text.toString();
    }

    /** Order 106's repair work item (the 3rd row in seed.sql). Looked up by the scenario, not hard-coded. */
    private static int workIdOfOrder106() {
        try (AppContext app = new AppContext(Database.inMemory())) {
            return app.service().getOrderDetails(ANNA, 106).works().get(0).id();
        }
    }

    private static User user(int id) {
        try (AppContext app = new AppContext(Database.inMemory())) {
            return app.users().findById(id).orElseThrow();
        }
    }
}

package com.repairshop;

import com.repairshop.infrastructure.AppContext;
import com.repairshop.infrastructure.Database;
import com.repairshop.model.Part;
import com.repairshop.model.RepairOrder;
import com.repairshop.model.User;
import com.repairshop.service.RepairOrderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/**
 * Shared setup for the tests: every test gets a fresh in-memory SQLite database
 * with the same sample data as the real application (src/main/resources/db/seed.sql).
 */
abstract class ServiceTestBase {

    protected AppContext app;
    protected RepairOrderService service;

    /** Employee of FixIT Repairs (organization 1). */
    protected User anna;
    /** Employee of PC Doctor (organization 2). */
    protected User ben;
    /** Customer 1 of FixIT Repairs, owns orders 101-104. */
    protected User john;
    /** Customer 3 of FixIT Repairs, owns order 105. */
    protected User lukas;

    @BeforeEach
    void setUpDatabase() {
        app = new AppContext(Database.inMemory());
        service = app.service();
        anna = user(1);
        ben = user(2);
        john = user(3);
        lukas = user(5);
    }

    @AfterEach
    void closeDatabase() {
        app.close();
    }

    protected User user(int id) {
        return app.users().findById(id).orElseThrow();
    }

    protected RepairOrder order(User employee, int orderId) {
        return service.getOrderDetails(employee, orderId).order();
    }

    protected int stockOf(User employee, int partId) {
        return service.partCatalog(employee).stream()
                .filter(part -> part.id() == partId)
                .findFirst()
                .map(Part::stock)
                .orElseThrow();
    }
}

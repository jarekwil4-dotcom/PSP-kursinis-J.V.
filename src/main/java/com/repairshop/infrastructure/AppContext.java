package com.repairshop.infrastructure;

import com.repairshop.repository.UserRepository;
import com.repairshop.service.RepairOrderService;

/**
 * Used by the JavaFX desktop program and the Phase II tests: opens one database,
 * prepares it (tables + sample data) and builds the system through {@link RepairSystem}.
 */
public class AppContext implements AutoCloseable {

    private final Database database;
    private final DatabaseInitializer initializer;
    private final RepairSystem system;

    public AppContext(Database database) {
        this.database = database;
        this.initializer = new DatabaseInitializer(database);
        initializer.initialize();
        this.system = RepairSystem.create(database);
    }

    public RepairOrderService service() {
        return system.service();
    }

    public UserRepository users() {
        return system.users();
    }

    public Database database() {
        return database;
    }

    public void resetToSampleData() {
        initializer.resetToSampleData();
    }

    @Override
    public void close() {
        database.close();
    }
}

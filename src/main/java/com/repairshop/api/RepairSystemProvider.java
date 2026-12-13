package com.repairshop.api;

import com.repairshop.infrastructure.Database;
import com.repairshop.infrastructure.DatabaseInitializer;
import com.repairshop.infrastructure.RepairSystem;
import com.repairshop.model.User;
import com.repairshop.model.UserCredentials;
import com.repairshop.service.RepairOrderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Gives every request its own database connection and its own service objects.
 * <p>
 * Stateless API: nothing about a user or an order is kept in the server's memory between requests.
 * Each request opens the database, does its work and closes it again, so any number of API
 * containers could run side by side on the same data.
 */
@Component
public class RepairSystemProvider {

    private final String databasePath;

    public RepairSystemProvider(@Value("${repair.db-path}") String databasePath) {
        this.databasePath = databasePath;
        // Create the tables and sample data once, when the server starts.
        try (Database database = Database.file(databasePath)) {
            new DatabaseInitializer(database).initialize();
        }
    }

    /** Runs one piece of work with a fresh connection and returns its result. */
    public <T> T call(Function<RepairOrderService, T> work) {
        try (Database database = Database.file(databasePath)) {
            return work.apply(RepairSystem.create(database).service());
        }
    }

    /** Same as {@link #call}, for work that returns nothing. */
    public void run(Consumer<RepairOrderService> work) {
        call(service -> {
            work.accept(service);
            return null;
        });
    }

    public Optional<User> findUser(int userId) {
        try (Database database = Database.file(databasePath)) {
            return RepairSystem.create(database).users().findById(userId);
        }
    }

    public Optional<UserCredentials> findCredentials(String username) {
        try (Database database = Database.file(databasePath)) {
            return RepairSystem.create(database).users().findCredentials(username);
        }
    }

    /** Puts the original sample data back. Used by the automated API tests. */
    public void resetToSampleData() {
        try (Database database = Database.file(databasePath)) {
            new DatabaseInitializer(database).resetToSampleData();
        }
    }
}

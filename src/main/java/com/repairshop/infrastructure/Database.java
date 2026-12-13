package com.repairshop.infrastructure;

import com.repairshop.repository.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * One SQLite connection.
 * The desktop program keeps one open for its whole run. The REST API (Phase III) opens a new one
 * for every request and closes it at the end, so the server keeps no state between requests.
 */
public class Database implements AutoCloseable {

    /** Environment variable that overrides where the database file is stored. */
    public static final String DB_PATH_VARIABLE = "REPAIR_DB_PATH";
    public static final String DEFAULT_DB_PATH = "repair-shop.db";

    private final Connection connection;

    public Database(String jdbcUrl) {
        try {
            this.connection = DriverManager.getConnection(jdbcUrl);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                // If another request is writing at the same moment, wait up to 5 s instead of failing.
                statement.execute("PRAGMA busy_timeout = 5000");
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not open the database " + jdbcUrl, e);
        }
    }

    /** Opens the database file configured by REPAIR_DB_PATH, or repair-shop.db in the current folder. */
    public static Database fromEnvironment() {
        String path = System.getenv(DB_PATH_VARIABLE);
        if (path == null || path.isBlank()) {
            path = DEFAULT_DB_PATH;
        }
        return file(path);
    }

    /** Opens (or creates) the database file at the given path. */
    public static Database file(String path) {
        return new Database("jdbc:sqlite:" + path);
    }

    /** A fresh, empty database that only exists in memory. Used by the automated tests. */
    public static Database inMemory() {
        return new Database("jdbc:sqlite::memory:");
    }

    public Connection connection() {
        return connection;
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new DataAccessException("Could not close the database", e);
        }
    }
}

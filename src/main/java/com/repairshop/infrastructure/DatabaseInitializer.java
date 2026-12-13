package com.repairshop.infrastructure;

import com.repairshop.repository.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.stream.Collectors;

/** Creates the tables and loads the sample data from the SQL files in src/main/resources/db. */
public class DatabaseInitializer {

    private static final List<String> TABLES_IN_DROP_ORDER = List.of(
            "repair_work", "orders", "parts", "faults", "computers", "users", "customers", "organizations");

    private final Database database;

    public DatabaseInitializer(Database database) {
        this.database = database;
    }

    /** Creates the tables if needed, and loads the sample data if the database is empty. */
    public void initialize() {
        runScript("/db/schema.sql");
        upgradeOlderDatabase();
        if (isEmpty()) {
            runScript("/db/seed.sql");
        }
    }

    /**
     * A database file created by the Phase II version lacks the Phase III columns.
     * "CREATE TABLE IF NOT EXISTS" does not change existing tables, so the columns are added here.
     * (Users of an old file have no username yet: use "Reset demo data" in the desktop program
     * or delete the file to get the Phase III sample data with logins.)
     */
    private void upgradeOlderDatabase() {
        addColumnIfMissing("organizations", "final_inspection_required", "INTEGER NOT NULL DEFAULT 0");
        addColumnIfMissing("users", "username", "TEXT");
        addColumnIfMissing("users", "password_hash", "TEXT");
    }

    private void addColumnIfMissing(String table, String column, String definition) {
        try (Statement statement = database.connection().createStatement()) {
            boolean exists = false;
            try (ResultSet columns = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
                while (columns.next()) {
                    if (column.equalsIgnoreCase(columns.getString("name"))) {
                        exists = true;
                    }
                }
            }
            if (!exists) {
                statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not upgrade table " + table, e);
        }
    }

    /** Deletes all data and loads the original sample data again (used by the "Reset demo data" button). */
    public void resetToSampleData() {
        try (Statement statement = database.connection().createStatement()) {
            for (String table : TABLES_IN_DROP_ORDER) {
                statement.execute("DROP TABLE IF EXISTS " + table);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not reset the database", e);
        }
        initialize();
    }

    private boolean isEmpty() {
        try (Statement statement = database.connection().createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM organizations")) {
            return !result.next() || result.getInt(1) == 0;
        } catch (SQLException e) {
            throw new DataAccessException("Could not check the database contents", e);
        }
    }

    private void runScript(String resourcePath) {
        String script = readResource(resourcePath);
        try (Statement statement = database.connection().createStatement()) {
            for (String sql : script.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not run " + resourcePath, e);
        }
    }

    /** Reads an SQL file and removes comment lines (lines starting with --). */
    private String readResource(String resourcePath) {
        try (InputStream input = getClass().getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IllegalStateException("Missing resource " + resourcePath);
            }
            String text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return text.lines()
                    .filter(line -> !line.trim().startsWith("--"))
                    .collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + resourcePath, e);
        }
    }
}

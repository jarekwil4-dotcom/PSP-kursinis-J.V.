package com.repairshop.infrastructure;

import com.repairshop.repository.DataAccessException;
import com.repairshop.repository.TransactionRunner;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

/** JDBC transaction: commits if the work succeeds, rolls everything back if it throws. */
public class JdbcTransactionRunner implements TransactionRunner {

    private final Database database;

    public JdbcTransactionRunner(Database database) {
        this.database = database;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        Connection connection = database.connection();
        try {
            connection.setAutoCommit(false);
            try {
                T result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Transaction failed", e);
        }
    }
}

package com.repairshop.infrastructure;

import com.repairshop.model.Computer;
import com.repairshop.model.Customer;
import com.repairshop.repository.CustomerRepository;
import com.repairshop.repository.DataAccessException;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Customers and computers in SQLite, always filtered by organization. */
public class JdbcCustomerRepository implements CustomerRepository {

    private final Database database;

    public JdbcCustomerRepository(Database database) {
        this.database = database;
    }

    @Override
    public Optional<Customer> findCustomer(int organizationId, int customerId) {
        String sql = "SELECT id, organization_id, name, phone FROM customers WHERE organization_id = ? AND id = ?";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setInt(1, organizationId);
            statement.setInt(2, customerId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Customer(row.getInt("id"), row.getInt("organization_id"),
                        row.getString("name"), row.getString("phone")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read customer " + customerId, e);
        }
    }

    @Override
    public Optional<Computer> findComputer(int organizationId, int computerId) {
        String sql = "SELECT id, organization_id, customer_id, model, ram_type, storage_interface "
                + "FROM computers WHERE organization_id = ? AND id = ?";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setInt(1, organizationId);
            statement.setInt(2, computerId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Computer(row.getInt("id"), row.getInt("organization_id"),
                        row.getInt("customer_id"), row.getString("model"),
                        row.getString("ram_type"), row.getString("storage_interface")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read computer " + computerId, e);
        }
    }
}

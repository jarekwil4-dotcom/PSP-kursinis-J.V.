package com.repairshop.infrastructure;

import com.repairshop.model.Part;
import com.repairshop.model.PartCategory;
import com.repairshop.repository.DataAccessException;
import com.repairshop.repository.PartRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Spare parts in SQLite, always filtered by organization. */
public class JdbcPartRepository implements PartRepository {

    private static final String SELECT = "SELECT id, organization_id, name, category, spec, stock FROM parts ";

    private final Database database;

    public JdbcPartRepository(Database database) {
        this.database = database;
    }

    @Override
    public Optional<Part> findById(int organizationId, int partId) {
        return query(SELECT + "WHERE organization_id = ? AND id = ?", organizationId, partId).stream().findFirst();
    }

    @Override
    public List<Part> findByOrganization(int organizationId) {
        return query(SELECT + "WHERE organization_id = ? ORDER BY id", organizationId);
    }

    @Override
    public boolean reserveOne(int organizationId, int partId) {
        // "stock > 0" in the WHERE clause means the stock can never go below zero.
        String sql = "UPDATE parts SET stock = stock - 1 WHERE id = ? AND organization_id = ? AND stock > 0";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setInt(1, partId);
            statement.setInt(2, organizationId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not reserve part " + partId, e);
        }
    }

    private List<Part> query(String sql, int... parameters) {
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setInt(i + 1, parameters[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<Part> parts = new ArrayList<>();
                while (rows.next()) {
                    parts.add(new Part(
                            rows.getInt("id"),
                            rows.getInt("organization_id"),
                            rows.getString("name"),
                            PartCategory.valueOf(rows.getString("category")),
                            rows.getString("spec"),
                            rows.getInt("stock")));
                }
                return parts;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read parts", e);
        }
    }
}

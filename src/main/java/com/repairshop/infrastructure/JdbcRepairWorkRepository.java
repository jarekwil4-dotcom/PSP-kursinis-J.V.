package com.repairshop.infrastructure;

import com.repairshop.model.RepairWork;
import com.repairshop.repository.DataAccessException;
import com.repairshop.repository.RepairWorkRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Repair work items in SQLite. */
public class JdbcRepairWorkRepository implements RepairWorkRepository {

    private final Database database;

    public JdbcRepairWorkRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<RepairWork> findByOrder(int orderId) {
        String sql = "SELECT id, order_id, description, done FROM repair_work WHERE order_id = ? ORDER BY id";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setInt(1, orderId);
            try (ResultSet rows = statement.executeQuery()) {
                List<RepairWork> works = new ArrayList<>();
                while (rows.next()) {
                    works.add(new RepairWork(rows.getInt("id"), rows.getInt("order_id"),
                            rows.getString("description"), rows.getInt("done") == 1));
                }
                return works;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read repair work for order " + orderId, e);
        }
    }

    @Override
    public RepairWork add(int orderId, String description) {
        String sql = "INSERT INTO repair_work (order_id, description, done) VALUES (?, ?, 0)";
        try (PreparedStatement statement = database.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, orderId);
            statement.setString(2, description);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                return new RepairWork(keys.getInt(1), orderId, description, false);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not add repair work to order " + orderId, e);
        }
    }

    @Override
    public boolean markDone(int orderId, int workId) {
        // "order_id = ?" makes sure a work item of another order cannot be changed this way.
        String sql = "UPDATE repair_work SET done = 1 WHERE id = ? AND order_id = ?";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setInt(1, workId);
            statement.setInt(2, orderId);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not update repair work " + workId, e);
        }
    }
}

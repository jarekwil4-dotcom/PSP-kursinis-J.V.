package com.repairshop.infrastructure;

import com.repairshop.model.OrderStatus;
import com.repairshop.model.RepairOrder;
import com.repairshop.repository.DataAccessException;
import com.repairshop.repository.OrderRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Orders in SQLite. Every query includes "organization_id = ?", so one client can never reach another's orders. */
public class JdbcOrderRepository implements OrderRepository {

    private static final String SELECT = "SELECT id, organization_id, customer_id, computer_id, fault_id, part_id, "
            + "status, final_inspection_passed, published_note FROM orders ";

    private final Database database;

    public JdbcOrderRepository(Database database) {
        this.database = database;
    }

    @Override
    public Optional<RepairOrder> findById(int organizationId, int orderId) {
        List<RepairOrder> result = query(SELECT + "WHERE organization_id = ? AND id = ?", organizationId, orderId);
        return result.stream().findFirst();
    }

    @Override
    public List<RepairOrder> findByOrganization(int organizationId) {
        return query(SELECT + "WHERE organization_id = ? ORDER BY id", organizationId);
    }

    @Override
    public List<RepairOrder> findByCustomer(int organizationId, int customerId) {
        return query(SELECT + "WHERE organization_id = ? AND customer_id = ? ORDER BY id", organizationId, customerId);
    }

    @Override
    public void update(RepairOrder order) {
        String sql = "UPDATE orders SET fault_id = ?, part_id = ?, status = ?, final_inspection_passed = ?, "
                + "published_note = ? WHERE id = ? AND organization_id = ?";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            JdbcHelper.setNullableInt(statement, 1, order.getFaultId());
            JdbcHelper.setNullableInt(statement, 2, order.getPartId());
            statement.setString(3, order.getStatus().name());
            if (order.getFinalInspectionPassed() == null) {
                statement.setNull(4, Types.INTEGER);
            } else {
                statement.setInt(4, order.getFinalInspectionPassed() ? 1 : 0);
            }
            statement.setString(5, order.getPublishedNote());
            statement.setInt(6, order.getId());
            statement.setInt(7, order.getOrganizationId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save order " + order.getId(), e);
        }
    }

    private List<RepairOrder> query(String sql, int... parameters) {
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setInt(i + 1, parameters[i]);
            }
            try (ResultSet rows = statement.executeQuery()) {
                List<RepairOrder> orders = new ArrayList<>();
                while (rows.next()) {
                    orders.add(map(rows));
                }
                return orders;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read orders", e);
        }
    }

    private RepairOrder map(ResultSet row) throws SQLException {
        Integer inspection = JdbcHelper.getNullableInt(row, "final_inspection_passed");
        return new RepairOrder(
                row.getInt("id"),
                row.getInt("organization_id"),
                row.getInt("customer_id"),
                row.getInt("computer_id"),
                JdbcHelper.getNullableInt(row, "fault_id"),
                JdbcHelper.getNullableInt(row, "part_id"),
                OrderStatus.valueOf(row.getString("status")),
                inspection == null ? null : inspection == 1,
                row.getString("published_note"));
    }
}

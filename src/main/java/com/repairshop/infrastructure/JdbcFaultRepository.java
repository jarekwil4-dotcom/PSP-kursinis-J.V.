package com.repairshop.infrastructure;

import com.repairshop.model.Fault;
import com.repairshop.model.PartCategory;
import com.repairshop.repository.DataAccessException;
import com.repairshop.repository.FaultRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The shared fault catalog in SQLite. */
public class JdbcFaultRepository implements FaultRepository {

    private static final String SELECT = "SELECT id, name, required_part_category, final_inspection_required FROM faults ";

    private final Database database;

    public JdbcFaultRepository(Database database) {
        this.database = database;
    }

    @Override
    public Optional<Fault> findById(int faultId) {
        try (PreparedStatement statement = database.connection().prepareStatement(SELECT + "WHERE id = ?")) {
            statement.setInt(1, faultId);
            return read(statement).stream().findFirst();
        } catch (SQLException e) {
            throw new DataAccessException("Could not read fault " + faultId, e);
        }
    }

    @Override
    public List<Fault> findAll() {
        try (PreparedStatement statement = database.connection().prepareStatement(SELECT + "ORDER BY id")) {
            return read(statement);
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the fault catalog", e);
        }
    }

    private List<Fault> read(PreparedStatement statement) throws SQLException {
        try (ResultSet rows = statement.executeQuery()) {
            List<Fault> faults = new ArrayList<>();
            while (rows.next()) {
                String category = rows.getString("required_part_category");
                faults.add(new Fault(
                        rows.getInt("id"),
                        rows.getString("name"),
                        category == null ? null : PartCategory.valueOf(category),
                        rows.getInt("final_inspection_required") == 1));
            }
            return faults;
        }
    }
}

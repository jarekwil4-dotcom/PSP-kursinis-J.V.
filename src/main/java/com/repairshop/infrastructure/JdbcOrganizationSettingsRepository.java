package com.repairshop.infrastructure;

import com.repairshop.model.OrganizationSettings;
import com.repairshop.repository.DataAccessException;
import com.repairshop.repository.OrganizationSettingsRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Organization settings, stored as columns of the "organizations" table. */
public class JdbcOrganizationSettingsRepository implements OrganizationSettingsRepository {

    private final Database database;

    public JdbcOrganizationSettingsRepository(Database database) {
        this.database = database;
    }

    @Override
    public OrganizationSettings find(int organizationId) {
        String sql = "SELECT final_inspection_required FROM organizations WHERE id = ?";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setInt(1, organizationId);
            try (ResultSet row = statement.executeQuery()) {
                boolean required = row.next() && row.getInt("final_inspection_required") == 1;
                return new OrganizationSettings(organizationId, required);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the settings of organization " + organizationId, e);
        }
    }

    @Override
    public void save(OrganizationSettings settings) {
        String sql = "UPDATE organizations SET final_inspection_required = ? WHERE id = ?";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setInt(1, settings.finalInspectionRequired() ? 1 : 0);
            statement.setInt(2, settings.organizationId());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the settings of organization " + settings.organizationId(), e);
        }
    }
}

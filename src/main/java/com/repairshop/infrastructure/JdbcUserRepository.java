package com.repairshop.infrastructure;

import com.repairshop.model.Role;
import com.repairshop.model.User;
import com.repairshop.model.UserCredentials;
import com.repairshop.repository.DataAccessException;
import com.repairshop.repository.UserRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The users in SQLite. */
public class JdbcUserRepository implements UserRepository {

    private static final String SELECT = "SELECT id, organization_id, name, role, customer_id FROM users ";

    private final Database database;

    public JdbcUserRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<User> findAll() {
        try (PreparedStatement statement = database.connection().prepareStatement(SELECT + "ORDER BY id")) {
            return read(statement);
        } catch (SQLException e) {
            throw new DataAccessException("Could not read users", e);
        }
    }

    @Override
    public Optional<User> findById(int userId) {
        try (PreparedStatement statement = database.connection().prepareStatement(SELECT + "WHERE id = ?")) {
            statement.setInt(1, userId);
            return read(statement).stream().findFirst();
        } catch (SQLException e) {
            throw new DataAccessException("Could not read user " + userId, e);
        }
    }

    @Override
    public Optional<UserCredentials> findCredentials(String username) {
        String sql = "SELECT id, username, password_hash FROM users WHERE lower(username) = lower(?)";
        try (PreparedStatement statement = database.connection().prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UserCredentials(row.getInt("id"), row.getString("username"),
                        row.getString("password_hash")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the login data of " + username, e);
        }
    }

    private List<User> read(PreparedStatement statement) throws SQLException {
        try (ResultSet rows = statement.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rows.next()) {
                users.add(new User(
                        rows.getInt("id"),
                        rows.getInt("organization_id"),
                        rows.getString("name"),
                        Role.valueOf(rows.getString("role")),
                        JdbcHelper.getNullableInt(rows, "customer_id")));
            }
            return users;
        }
    }
}

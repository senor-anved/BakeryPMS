package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.users.User;
import org.bakery.favorite.core.repository.UserRepository;
import org.bakery.favorite.core.users.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Пользователи в PostgreSQL. */
public final class PostgresUserRepository implements UserRepository {

    private static final String COLUMNS = "id, username, password_hash, role";

    private final ConnectionProvider connectionProvider;

    public PostgresUserRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM users WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось найти пользователя «" + username + "»", e);
        }
    }

    @Override
    public Optional<User> findById(long id) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM users WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось найти пользователя id=" + id, e);
        }
    }

    @Override
    public void updatePassword(long id, String passwordHash) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE users SET password_hash = ? WHERE id = ?")) {
            statement.setString(1, passwordHash);
            statement.setLong(2, id);
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Пользователь", id);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось сменить пароль пользователя id=" + id, e);
        }
    }

    @Override
    public User create(String username, String passwordHash, Role role) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?) "
                             + "RETURNING id")) {
            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, role.name());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return new User(resultSet.getLong(1), username, passwordHash, role);
            }
        } catch (SQLException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new DuplicateNameException("Пользователь", username);
            }
            throw new DatabaseException("Не удалось создать пользователя «" + username + "»", e);
        }
    }

    @Override
    public List<User> findAll() {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM users");
             ResultSet resultSet = statement.executeQuery()) {

            List<User> users = new ArrayList<>();
            while (resultSet.next()) {
                users.add(map(resultSet));
            }
            return users;
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать пользователей", e);
        }
    }

    private static User map(ResultSet resultSet) throws SQLException {
        return new User(
                resultSet.getLong("id"),
                resultSet.getString("username"),
                resultSet.getString("password_hash"),
                Role.valueOf(resultSet.getString("role")));
    }
}

package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.UnitType;
import org.bakery.favorite.core.repository.IngredientRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Справочник сырья в PostgreSQL.
 *
 * <p>Поведение совпадает с реализацией в памяти: поиск отдаёт новые объекты,
 * собранные из строк таблицы, поэтому изменение найденного объекта не меняет
 * базу, пока его не сохранили через {@link #save}.
 */
public final class PostgresIngredientRepository implements IngredientRepository {

    private static final String COLUMNS = "id, name, unit_type, stock";

    private final ConnectionProvider connectionProvider;

    public PostgresIngredientRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public Ingredient save(Ingredient ingredient) {
        if (ingredient == null) {
            throw new IllegalArgumentException("Ингредиент не может быть пустым!");
        }
        try (Connection connection = connectionProvider.open()) {
            long id = ingredient.getId() == null
                    ? insert(connection, ingredient)
                    : update(connection, ingredient);

            return findById(connection, id).orElseThrow(() -> new DatabaseException(
                    "Сырьё id=" + id + " исчезло сразу после сохранения", null));
        } catch (SQLException e) {
            throw translate(e, ingredient.getName());
        }
    }

    @Override
    public Optional<Ingredient> findById(long id) {
        try (Connection connection = connectionProvider.open()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать сырьё id=" + id, e);
        }
    }

    @Override
    public Optional<Ingredient> findByName(String name) {
        String sql = "SELECT " + COLUMNS + " FROM ingredients WHERE name = ?";
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось найти сырьё «" + name + "»", e);
        }
    }

    @Override
    public List<Ingredient> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM ingredients";
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            List<Ingredient> ingredients = new ArrayList<>();
            while (resultSet.next()) {
                ingredients.add(map(resultSet));
            }
            return ingredients;
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать справочник сырья", e);
        }
    }

    @Override
    public void deleteById(long id) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM ingredients WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            if (SqlErrors.isForeignKeyViolation(e)) {
                throw new DatabaseException("Сырьё id=" + id
                        + " входит в техкарту: сначала удалите техкарту", e);
            }
            throw new DatabaseException("Не удалось удалить сырьё id=" + id, e);
        }
    }

    private static long insert(Connection connection, Ingredient ingredient) throws SQLException {
        String sql = "INSERT INTO ingredients (name, unit_type, stock) VALUES (?, ?, ?) RETURNING id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, ingredient.getName());
            statement.setString(2, ingredient.getUnitType().name());
            statement.setLong(3, ingredient.getStock());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    private static long update(Connection connection, Ingredient ingredient) throws SQLException {
        String sql = "UPDATE ingredients SET name = ?, unit_type = ?, stock = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, ingredient.getName());
            statement.setString(2, ingredient.getUnitType().name());
            statement.setLong(3, ingredient.getStock());
            statement.setLong(4, ingredient.getId());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Сырьё", ingredient.getId());
            }
            return ingredient.getId();
        }
    }

    private static Optional<Ingredient> findById(Connection connection, long id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM ingredients WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        }
    }

    private static Ingredient map(ResultSet resultSet) throws SQLException {
        return new Ingredient(
                resultSet.getLong("id"),
                resultSet.getString("name"),
                UnitType.valueOf(resultSet.getString("unit_type")),
                resultSet.getLong("stock"));
    }

    @Override
    public Ingredient receive(long id, long amount) {
        requirePositive(amount);
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE ingredients SET stock = stock + ? WHERE id = ?")) {
            statement.setLong(1, amount);
            statement.setLong(2, id);
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Сырьё", id);
            }
            return findById(connection, id).orElseThrow(() -> new DatabaseException(
                    "Сырьё id=" + id + " исчезло после приёма", null));
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось принять сырьё id=" + id, e);
        }
    }

    @Override
    public Ingredient writeOff(long id, long amount) {
        requirePositive(amount);
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE ingredients SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
            statement.setLong(1, amount);
            statement.setLong(2, id);
            statement.setLong(3, amount);
            if (statement.executeUpdate() == 0) {
                throw notEnoughOrMissing(connection, id, amount);
            }
            return findById(connection, id).orElseThrow(() -> new DatabaseException(
                    "Сырьё id=" + id + " исчезло после списания", null));
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось списать сырьё id=" + id, e);
        }
    }

    /**
     * Различить две причины, по которым UPDATE не изменил ни строки:
     * записи нет или остатка не хватает.
     */
    private static RuntimeException notEnoughOrMissing(Connection connection, long id, long amount)
            throws SQLException {
        Optional<Ingredient> current = findById(connection, id);
        if (current.isEmpty()) {
            return new EntityNotFoundException("Сырьё", id);
        }
        Ingredient ingredient = current.get();
        return new InsufficientStockException(ingredient.getName(), amount,
                ingredient.getStock(), ingredient.getUnitType());
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Количество должно быть положительным: " + amount);
        }
    }

    private RuntimeException translate(SQLException e, String name) {
        if (SqlErrors.isUniqueViolation(e)) {
            return new DuplicateNameException("Сырьё", name);
        }
        return new DatabaseException("Не удалось сохранить сырьё «" + name + "»", e);
    }
}

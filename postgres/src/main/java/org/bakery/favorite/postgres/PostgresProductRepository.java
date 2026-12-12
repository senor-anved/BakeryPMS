package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.UnitType;
import org.bakery.favorite.core.repository.ProductRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Справочник изделий в PostgreSQL. */
public final class PostgresProductRepository implements ProductRepository {

    private static final String COLUMNS = "id, name, stock";

    private final ConnectionProvider connectionProvider;

    public PostgresProductRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public Product save(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Изделие не может быть пустым!");
        }
        try (Connection connection = connectionProvider.open()) {
            long id = product.getId() == null
                    ? insert(connection, product)
                    : update(connection, product);

            return findById(connection, id).orElseThrow(() -> new DatabaseException(
                    "Изделие id=" + id + " исчезло сразу после сохранения", null));
        } catch (SQLException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new DuplicateNameException("Изделие", product.getName());
            }
            throw new DatabaseException("Не удалось сохранить изделие «" + product.getName() + "»", e);
        }
    }

    @Override
    public Optional<Product> findById(long id) {
        try (Connection connection = connectionProvider.open()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать изделие id=" + id, e);
        }
    }

    private static Optional<Product> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT " + COLUMNS + " FROM products WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Product> findByName(String name) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM products WHERE name = ?")) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось найти изделие «" + name + "»", e);
        }
    }

    @Override
    public List<Product> findAll() {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM products");
             ResultSet resultSet = statement.executeQuery()) {

            List<Product> products = new ArrayList<>();
            while (resultSet.next()) {
                products.add(map(resultSet));
            }
            return products;
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать справочник изделий", e);
        }
    }

    @Override
    public void deleteById(long id) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM products WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось удалить изделие id=" + id, e);
        }
    }

    @Override
    public Product receive(long id, long count) {
        requirePositive(count);
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE products SET stock = stock + ? WHERE id = ?")) {
            statement.setLong(1, count);
            statement.setLong(2, id);
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Изделие", id);
            }
            return findById(connection, id).orElseThrow(() -> new DatabaseException(
                    "Изделие id=" + id + " исчезло после приёма", null));
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось принять изделие id=" + id, e);
        }
    }

    @Override
    public Product writeOff(long id, long count) {
        requirePositive(count);
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
            statement.setLong(1, count);
            statement.setLong(2, id);
            statement.setLong(3, count);
            if (statement.executeUpdate() == 0) {
                throw notEnoughOrMissing(connection, id, count);
            }
            return findById(connection, id).orElseThrow(() -> new DatabaseException(
                    "Изделие id=" + id + " исчезло после списания", null));
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось списать изделие id=" + id, e);
        }
    }

    /** Различить две причины, по которым UPDATE не изменил ни строки. */
    private static RuntimeException notEnoughOrMissing(Connection connection, long id, long count)
            throws SQLException {
        Optional<Product> current = findById(connection, id);
        if (current.isEmpty()) {
            return new EntityNotFoundException("Изделие", id);
        }
        Product product = current.get();
        return new InsufficientStockException(product.getName(), count, product.getStock(),
                UnitType.PIECE);
    }

    private static void requirePositive(long count) {
        if (count <= 0) {
            throw new IllegalArgumentException("Количество должно быть положительным: " + count);
        }
    }

    private static long insert(Connection connection, Product product) throws SQLException {
        String sql = "INSERT INTO products (name, stock) VALUES (?, ?) RETURNING id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, product.getName());
            statement.setLong(2, product.getStock());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    private static long update(Connection connection, Product product) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE products SET name = ?, stock = ? WHERE id = ?")) {
            statement.setString(1, product.getName());
            statement.setLong(2, product.getStock());
            statement.setLong(3, product.getId());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Изделие", product.getId());
            }
            return product.getId();
        }
    }

    private static Product map(ResultSet resultSet) throws SQLException {
        return new Product(
                resultSet.getLong("id"),
                resultSet.getString("name"),
                resultSet.getLong("stock"));
    }
}

package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.DuplicateTechCardException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.TechCardItem;
import org.bakery.favorite.core.model.UnitType;
import org.bakery.favorite.core.repository.TechCardRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Техкарты в PostgreSQL.
 *
 * <p>Сохранение идёт одной транзакцией: заголовок техкарты и её состав либо
 * записываются вместе, либо не записываются вовсе. Иначе при ошибке на середине
 * состава в базе осталась бы техкарта с половиной строк — и проверка остатков
 * на выпечке считала бы не то.
 */
public final class PostgresTechCardRepository implements TechCardRepository {

    private static final String CARD_QUERY = """
            SELECT tc.id AS card_id,
                   p.id AS product_id,
                   p.name AS product_name,
                   p.stock AS product_stock
            FROM tech_cards tc
            JOIN products p ON p.id = tc.product_id
            """;

    private static final String ITEMS_QUERY = """
            SELECT i.id AS ingredient_id,
                   i.name AS ingredient_name,
                   i.unit_type,
                   i.stock,
                   tci.quantity
            FROM tech_card_items tci
            JOIN ingredients i ON i.id = tci.ingredient_id
            WHERE tci.tech_card_id = ?
            ORDER BY tci.id
            """;

    private final ConnectionProvider connectionProvider;

    public PostgresTechCardRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public TechCard save(TechCard techCard) {
        if (techCard == null) {
            throw new IllegalArgumentException("Техкарта не может быть пустой!");
        }
        Product product = techCard.getProduct();
        if (product == null || product.getId() == null) {
            throw new IllegalArgumentException("Изделие техкарты ещё не сохранено");
        }

        try (Connection connection = connectionProvider.open()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            long cardId;
            try {
                cardId = techCard.getId() == null
                        ? insertCard(connection, techCard)
                        : updateCard(connection, techCard);
                replaceItems(connection, cardId, techCard);
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw translate(e, product.getName());
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }

            return findById(connection, cardId).orElseThrow(() -> new DatabaseException(
                    "Техкарта id=" + cardId + " исчезла сразу после сохранения", null));
        } catch (SQLException e) {
            throw new DatabaseException(
                    "Не удалось сохранить техкарту изделия «" + product.getName() + "»", e);
        }
    }

    @Override
    public Optional<TechCard> findById(long id) {
        try (Connection connection = connectionProvider.open()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать техкарту id=" + id, e);
        }
    }

    @Override
    public Optional<TechCard> findByProductId(long productId) {
        return findOne(CARD_QUERY + " WHERE tc.product_id = ?",
                productId, "Не удалось прочитать техкарту изделия id=" + productId);
    }

    @Override
    public List<TechCard> findAll() {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(CARD_QUERY);
             ResultSet resultSet = statement.executeQuery()) {

            List<TechCard> cards = new ArrayList<>();
            while (resultSet.next()) {
                cards.add(build(connection, resultSet));
            }
            return cards;
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось прочитать техкарты", e);
        }
    }

    @Override
    public void deleteById(long id) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM tech_cards WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Не удалось удалить техкарту id=" + id, e);
        }
    }

    private Optional<TechCard> findOne(String sql, long parameter, String message) {
        try (Connection connection = connectionProvider.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, parameter);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(build(connection, resultSet));
            }
        } catch (SQLException e) {
            throw new DatabaseException(message, e);
        }
    }

    private Optional<TechCard> findById(Connection connection, long id) throws SQLException {
        String sql = CARD_QUERY + " WHERE tc.id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(build(connection, resultSet));
            }
        }
    }

    private static long insertCard(Connection connection, TechCard techCard) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO tech_cards (product_id) VALUES (?) RETURNING id")) {
            statement.setLong(1, techCard.getProduct().getId());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    private static long updateCard(Connection connection, TechCard techCard) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE tech_cards SET product_id = ? WHERE id = ?")) {
            statement.setLong(1, techCard.getProduct().getId());
            statement.setLong(2, techCard.getId());
            if (statement.executeUpdate() == 0) {
                throw new EntityNotFoundException("Техкарта", techCard.getId());
            }
            return techCard.getId();
        }
    }

    /** Состав заменяется целиком: так обновление техкарты не оставляет старых строк. */
    private static void replaceItems(Connection connection, long cardId, TechCard techCard)
            throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM tech_card_items WHERE tech_card_id = ?")) {
            delete.setLong(1, cardId);
            delete.executeUpdate();
        }

        String sql = "INSERT INTO tech_card_items (tech_card_id, ingredient_id, quantity) "
                + "VALUES (?, ?, ?)";
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            for (TechCardItem item : techCard.getItems()) {
                Long ingredientId = item.getIngredient().getId();
                if (ingredientId == null) {
                    throw new IllegalArgumentException(
                            "Сырьё «" + item.getIngredient().getName() + "» ещё не сохранено");
                }
                insert.setLong(1, cardId);
                insert.setLong(2, ingredientId);
                insert.setLong(3, item.getQuantity());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private static TechCard build(Connection connection, ResultSet resultSet) throws SQLException {
        long cardId = resultSet.getLong("card_id");
        Product product = new Product(
                resultSet.getLong("product_id"),
                resultSet.getString("product_name"),
                resultSet.getLong("product_stock"));

        TechCard card = new TechCard(cardId, product);
        for (TechCardItem item : items(connection, cardId)) {
            card.addItem(item.getIngredient(), item.getQuantity());
        }
        return card;
    }

    private static List<TechCardItem> items(Connection connection, long cardId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(ITEMS_QUERY)) {
            statement.setLong(1, cardId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<TechCardItem> items = new ArrayList<>();
                while (resultSet.next()) {
                    Ingredient ingredient = new Ingredient(
                            resultSet.getLong("ingredient_id"),
                            resultSet.getString("ingredient_name"),
                            UnitType.valueOf(resultSet.getString("unit_type")),
                            resultSet.getLong("stock"));
                    items.add(new TechCardItem(ingredient, resultSet.getLong("quantity")));
                }
                return items;
            }
        }
    }

    private RuntimeException translate(SQLException e, String productName) {
        if (SqlErrors.isUniqueViolation(e)) {
            return new DuplicateTechCardException(productName);
        }
        if (SqlErrors.isForeignKeyViolation(e)) {
            return new DatabaseException(
                    "Сырьё или изделие техкарты не сохранены: «" + productName + "»", e);
        }
        return new DatabaseException(
                "Не удалось сохранить техкарту изделия «" + productName + "»", e);
    }
}

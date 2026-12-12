package org.bakery.favorite.postgres;

import org.junit.jupiter.api.Assumptions;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Подготовка тестовой базы.
 *
 * <p>Если {@code db.properties} нет или PostgreSQL недоступен, тест помечается
 * пропущенным: на чужой машине без базы тесты не должны выглядеть поломкой.
 */
final class TestDatabase {

    private static final String TRUNCATE = "TRUNCATE tech_card_items, tech_cards, "
            + "ingredients, products, users RESTART IDENTITY CASCADE";

    private TestDatabase() {
    }

    /** Конфигурация тестовой базы; тест пропускается, если базы нет. */
    static DatabaseConfig configOrSkip() {
        DatabaseConfig config;
        try {
            config = DatabaseConfig.load();
        } catch (IllegalStateException e) {
            Assumptions.abort("Тесты с базой пропущены: " + e.getMessage());
            return null;
        }

        ConnectionFactory factory = ConnectionFactory.forTests(config);
        try (Connection connection = factory.open()) {
            if (!connection.isValid(2)) {
                Assumptions.abort("Тесты с базой пропущены: соединение не работает");
            }
        } catch (SQLException e) {
            Assumptions.abort("Тесты с базой пропущены: " + e.getMessage());
        }
        return config;
    }

    static ConnectionFactory factoryOrSkip() {
        return ConnectionFactory.forTests(configOrSkip());
    }

    /** Применить миграции и очистить таблицы, вернув счётчики id к единице. */
    static void prepare(ConnectionFactory factory) {
        new MigrationRunner(factory).migrate();
        try (Connection connection = factory.open();
             Statement statement = connection.createStatement()) {
            statement.execute(TRUNCATE);
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось очистить тестовую базу", e);
        }
    }

    /** Количество строк в таблице — для проверки, что данные не записались. */
    static long count(ConnectionFactory factory, String table) {
        try (Connection connection = factory.open();
             Statement statement = connection.createStatement();
             var resultSet = statement.executeQuery("SELECT count(*) FROM " + table)) {
            resultSet.next();
            return resultSet.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось посчитать строки в " + table, e);
        }
    }
}

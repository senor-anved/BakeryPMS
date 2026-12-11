package org.bakery.favorite.postgres;

import org.junit.jupiter.api.Assumptions;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Подключение к тестовой базе.
 *
 * <p>Если {@code db.properties} нет или PostgreSQL недоступен, тест помечается
 * пропущенным: на чужой машине без базы тесты не должны выглядеть поломкой.
 */
final class TestDatabase {

    private TestDatabase() {
    }

    static ConnectionFactory factoryOrSkip() {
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
        return factory;
    }
}

package org.bakery.favorite.postgres;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Пул соединений: выдача, лимит, возврат и закрытие. */
class ConnectionPoolTest {

    private static final long TIMEOUT_MILLIS = 300;

    @Test
    @DisplayName("соединение возвращается в пул, а не закрывается")
    void connectionIsReturnedToPool() throws SQLException {
        DatabaseConfig config = TestDatabase.configOrSkip();

        try (ConnectionPool pool = new ConnectionPool(config, 2, TIMEOUT_MILLIS)) {
            try (Connection connection = pool.open()) {
                assertFalse(connection.isClosed(), "соединение должно быть открыто");
            }
            assertEquals(1, pool.idleCount(), "после close() соединение должно быть в пуле");

            try (Connection again = pool.open()) {
                assertFalse(again.isClosed());
            }
        }
    }

    @Test
    @DisplayName("пул не выдаёт больше соединений, чем разрешено")
    void limitIsEnforced() throws SQLException {
        DatabaseConfig config = TestDatabase.configOrSkip();

        try (ConnectionPool pool = new ConnectionPool(config, 1, TIMEOUT_MILLIS)) {
            Connection first = pool.open();
            try {
                SQLException error = assertThrows(SQLException.class, pool::open);
                assertTrue(error.getMessage().contains("пул занят"), error.getMessage());
            } finally {
                first.close();
            }

            // после возврата место снова доступно
            try (Connection second = pool.open()) {
                assertFalse(second.isClosed());
            }
        }
    }

    @Test
    @DisplayName("соединение из пула работает как обычное")
    void connectionWorks() throws SQLException {
        DatabaseConfig config = TestDatabase.configOrSkip();

        try (ConnectionPool pool = new ConnectionPool(config, 1, TIMEOUT_MILLIS);
             Connection connection = pool.open();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT 1")) {
            assertTrue(resultSet.next());
            assertEquals(1, resultSet.getInt(1));
        }
    }

    @Test
    @DisplayName("после закрытия пула соединения не выдаются")
    void closedPoolRejects() throws SQLException {
        DatabaseConfig config = TestDatabase.configOrSkip();
        ConnectionPool pool = new ConnectionPool(config, 1, TIMEOUT_MILLIS);
        pool.close();

        assertThrows(SQLException.class, pool::open);
        assertEquals(0, pool.idleCount());
    }
}

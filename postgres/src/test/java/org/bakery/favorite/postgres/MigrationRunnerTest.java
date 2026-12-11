package org.bakery.favorite.postgres;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Проверка миграций на настоящей тестовой базе. */
class MigrationRunnerTest {

    private static ConnectionFactory factory;

    @BeforeAll
    static void connect() {
        factory = TestDatabase.factoryOrSkip();
    }

    @Test
    @DisplayName("V1 создаёт таблицы схемы и служебную таблицу версий")
    void appliesInitMigration() throws SQLException {
        new MigrationRunner(factory).migrate();

        try (Connection connection = factory.open()) {
            assertTrue(tableExists(connection, "ingredients"), "нет таблицы ingredients");
            assertTrue(tableExists(connection, "products"), "нет таблицы products");
            assertTrue(tableExists(connection, "tech_cards"), "нет таблицы tech_cards");
            assertTrue(tableExists(connection, "tech_card_items"), "нет таблицы tech_card_items");
            assertTrue(tableExists(connection, "schema_migrations"), "нет таблицы schema_migrations");
        }
    }

    @Test
    @DisplayName("повторный запуск ничего не применяет")
    void secondRunAppliesNothing() {
        MigrationRunner runner = new MigrationRunner(factory);
        runner.migrate();

        assertTrue(runner.migrate().isEmpty(), "миграции применились повторно");
    }

    @Test
    @DisplayName("связь 1:1 — вторую техкарту для изделия база не принимает")
    void techCardIsUniquePerProduct() throws SQLException {
        new MigrationRunner(factory).migrate();

        try (Connection connection = factory.open()) {
            execute(connection, "DELETE FROM tech_card_items");
            execute(connection, "DELETE FROM tech_cards");
            execute(connection, "DELETE FROM ingredients");
            execute(connection, "DELETE FROM products");

            long productId = insertProduct(connection, "Багет");
            execute(connection, "INSERT INTO tech_cards (product_id) VALUES (" + productId + ")");

            assertThrows(SQLException.class,
                    () -> execute(connection,
                            "INSERT INTO tech_cards (product_id) VALUES (" + productId + ")"),
                    "база должна отвергнуть вторую техкарту: UNIQUE(product_id)");
        }
    }

    @Test
    @DisplayName("CHECK не даёт записать отрицательный остаток")
    void stockCannotBeNegative() throws SQLException {
        new MigrationRunner(factory).migrate();

        try (Connection connection = factory.open()) {
            assertThrows(SQLException.class,
                    () -> execute(connection,
                            "INSERT INTO products (name, stock) VALUES ('Брак', -1)"));
        }
    }

    private static boolean tableExists(Connection connection, String table) throws SQLException {
        String sql = "SELECT 1 FROM information_schema.tables "
                + "WHERE table_schema = 'public' AND table_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static long insertProduct(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO products (name) VALUES (?) RETURNING id")) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }
}

package org.bakery.favorite.postgres;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Применяет SQL-миграции из {@code db/migration} (копируются туда при сборке).
 *
 * <p>Учёт ведётся в таблице {@code schema_migrations}: применившаяся миграция
 * записывается и второй раз не выполняется. Каждая миграция идёт в своей
 * транзакции — в PostgreSQL DDL транзакционен, поэтому полуприменённой миграции
 * не остаётся.
 *
 * <p>Список файлов читается из {@code index.txt}, который готовит Gradle:
 * перечислить содержимое каталога внутри jar средствами JDK нельзя.
 */
public final class MigrationRunner {

    private static final String INDEX_RESOURCE = "/db/migration/index.txt";
    private static final String MIGRATIONS_DIR = "/db/migration/";
    private static final Pattern FILE_PATTERN = Pattern.compile("V(\\d+)__.+\\.sql");

    private static final String CREATE_MIGRATIONS_TABLE = """
            CREATE TABLE IF NOT EXISTS schema_migrations (
                version    VARCHAR(20) PRIMARY KEY,
                file_name  VARCHAR(120) NOT NULL,
                applied_at TIMESTAMPTZ NOT NULL DEFAULT now()
            )
            """;

    private final ConnectionProvider connectionProvider;

    public MigrationRunner(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
    }

    /**
     * Применить недостающие миграции.
     *
     * @return имена применённых файлов; пустой список — схема уже актуальна
     */
    public List<String> migrate() {
        List<String> applied = new ArrayList<>();
        try (Connection connection = connectionProvider.open()) {
            ensureMigrationsTable(connection);
            Set<String> done = appliedVersions(connection);
            for (String file : migrationFiles()) {
                String version = versionOf(file);
                if (done.contains(version)) {
                    continue;
                }
                apply(connection, file, version);
                applied.add(file);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось применить миграции: " + e.getMessage(), e);
        }
        return applied;
    }

    private static void ensureMigrationsTable(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(CREATE_MIGRATIONS_TABLE);
        }
    }

    private static Set<String> appliedVersions(Connection connection) throws SQLException {
        Set<String> versions = new HashSet<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT version FROM schema_migrations")) {
            while (resultSet.next()) {
                versions.add(resultSet.getString(1));
            }
        }
        return versions;
    }

    private static List<String> migrationFiles() {
        List<String> files = new ArrayList<>();
        Set<String> versions = new HashSet<>();
        for (String line : readResource(INDEX_RESOURCE).split("\n")) {
            String file = line.strip();
            if (file.isEmpty()) {
                continue;
            }
            if (!versions.add(versionOf(file))) {
                throw new IllegalStateException("Две миграции с одним номером: " + file);
            }
            files.add(file);
        }
        return files;
    }

    private static String versionOf(String fileName) {
        Matcher matcher = FILE_PATTERN.matcher(fileName);
        if (!matcher.matches()) {
            throw new IllegalStateException(
                    "Неверное имя миграции: " + fileName + " (ожидается V<номер>__<описание>.sql)");
        }
        return matcher.group(1);
    }

    private static void apply(Connection connection, String file, String version) throws SQLException {
        String sql = readResource(MIGRATIONS_DIR + file);
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO schema_migrations (version, file_name) VALUES (?, ?)")) {
                insert.setString(1, version);
                insert.setString(2, file);
                insert.executeUpdate();
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw new SQLException("Миграция " + file + " не применена: " + e.getMessage(), e);
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    private static String readResource(String name) {
        try (InputStream input = MigrationRunner.class.getResourceAsStream(name)) {
            if (input == null) {
                throw new IllegalStateException("Не найден ресурс " + name);
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            input.transferTo(buffer);
            return buffer.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать " + name, e);
        }
    }
}

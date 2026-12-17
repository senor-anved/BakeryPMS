package org.bakery.favorite.postgres;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Открывает соединения через {@link DriverManager}.
 *
 * <p>Пула соединений нет намеренно: CLI работает с базой в одиночку, а пул — это
 * отдельная библиотека и отдельный набор проблем. Каждая операция репозитория
 * открывает соединение и закрывает его в try-with-resources.
 */
public final class ConnectionFactory implements ConnectionProvider {

    private final String url;
    private final String user;
    private final String password;

    public ConnectionFactory(String url, String user, String password) {
        this.url = Objects.requireNonNull(url, "url");
        this.user = Objects.requireNonNull(user, "user");
        this.password = Objects.requireNonNull(password, "password");
    }

    /** Фабрика для рабочей базы. */
    public static ConnectionFactory forApp(DatabaseConfig config) {
        return new ConnectionFactory(config.url(), config.user(), config.password());
    }

    /** Фабрика для тестовой базы: отдельная база, чтобы тесты не портили рабочие данные. */
    public static ConnectionFactory forTests(DatabaseConfig config) {
        return new ConnectionFactory(config.testUrl(), config.user(), config.password());
    }

    @Override
    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String url() {
        return url;
    }
}

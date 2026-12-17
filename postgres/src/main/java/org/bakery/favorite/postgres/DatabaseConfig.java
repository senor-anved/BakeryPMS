package org.bakery.favorite.postgres;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.Properties;

/**
 * Параметры подключения к PostgreSQL из {@code db.properties} в classpath.
 *
 * <p>Файл {@code db.properties.example} лежит в репозитории, а {@code db.properties}
 * с настоящим паролем — нет. Так учётные данные не попадают в git, и при этом
 * видно, какие ключи нужны.
 */
public record DatabaseConfig(String url, String testUrl, String user, String password) {

    private static final String RESOURCE = "/db.properties";

    public DatabaseConfig {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(testUrl, "testUrl");
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(password, "password");
    }

    /** Прочитать {@code db.properties} из classpath. */
    public static DatabaseConfig load() {
        Properties properties = new Properties();
        try (InputStream input = DatabaseConfig.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException(
                        "Не найден db.properties. Скопируйте db.properties.example "
                                + "в postgres/src/main/resources/db.properties");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать db.properties", e);
        }

        // Системное свойство позволяет тестам веба направить приложение
        // на тестовую базу, не трогая рабочие данные.
        String url = System.getProperty("bakery.jdbc.url", required(properties, "jdbc.url"));

        return new DatabaseConfig(
                url,
                required(properties, "jdbc.test.url"),
                required(properties, "jdbc.user"),
                // пароль может быть пустым: некоторые локальные установки пускают без него
                properties.getProperty("jdbc.password", "").strip());
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("В db.properties не задан ключ " + key);
        }
        return value.strip();
    }
}

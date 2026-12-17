package org.bakery.favorite.postgres;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Источник соединений. Реализации: {@link ConnectionFactory} (новое соединение
 * на каждый вызов) и {@link ConnectionPool} (переиспользование).
 *
 * <p>Репозитории зависят от интерфейса, поэтому пул подключается без правок
 * в коде доступа к данным.
 */
public interface ConnectionProvider {

    Connection open() throws SQLException;
}

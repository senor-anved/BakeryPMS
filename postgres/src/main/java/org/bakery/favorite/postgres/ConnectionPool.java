package org.bakery.favorite.postgres;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Пул соединений без сторонних библиотек.
 *
 * <p>Зачем: Tomcat обрабатывает запросы в нескольких потоках, а открытие
 * соединения — это TCP-рукопожатие, аутентификация и выделение процесса
 * в PostgreSQL. На каждый запрос это дорого, и при десятке одновременных
 * запросов сервер упрётся в {@code max_connections}.
 *
 * <p>Как работает: {@code Semaphore} ограничивает число выданных соединений,
 * очередь хранит свободные. {@link #open()} выдаёт свободное или создаёт новое,
 * а возвращённый объект — динамический прокси: его {@code close()} не закрывает
 * соединение, а возвращает в очередь.
 *
 * <p>Соединение проверяется через {@code isValid} перед выдачей: если база
 * перезапускалась, «мёртвое» соединение заменяется новым.
 */
public final class ConnectionPool implements ConnectionProvider, AutoCloseable {

    static {
        try {
            // В веб-приложении DriverManager игнорирует драйверы, зарегистрированные
            // другим загрузчиком классов: Tomcat грузит драйвер из WEB-INF/lib своим
            // загрузчиком, а автопоиск идёт в системном. Явная загрузка регистрирует
            // драйвер в том загрузчике, откуда пришёл вызов.
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Нет драйвера PostgreSQL в classpath", e);
        }
    }

    private static final long VALIDATION_TIMEOUT_SECONDS = 1;

    private final String url;
    private final String user;
    private final String password;
    private final int maxSize;
    private final long borrowTimeoutMillis;

    private final BlockingQueue<Connection> idle;
    private final Semaphore permits;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public ConnectionPool(DatabaseConfig config, int maxSize, long borrowTimeoutMillis) {
        this(config.url(), config.user(), config.password(), maxSize, borrowTimeoutMillis);
    }

    public ConnectionPool(String url, String user, String password,
                          int maxSize, long borrowTimeoutMillis) {
        if (maxSize <= 0) {
            throw new IllegalArgumentException("Размер пула должен быть положительным: " + maxSize);
        }
        this.url = url;
        this.user = user;
        this.password = password;
        this.maxSize = maxSize;
        this.borrowTimeoutMillis = borrowTimeoutMillis;
        this.idle = new ArrayBlockingQueue<>(maxSize);
        this.permits = new Semaphore(maxSize);
    }

    @Override
    public Connection open() throws SQLException {
        if (closed.get()) {
            throw new SQLException("Пул соединений закрыт");
        }
        boolean acquired;
        try {
            acquired = permits.tryAcquire(borrowTimeoutMillis, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Ожидание соединения прервано", e);
        }
        if (!acquired) {
            throw new SQLException("Нет свободных соединений: пул занят (максимум " + maxSize + ")");
        }

        try {
            Connection connection = idle.poll();
            if (connection == null || !connection.isValid((int) VALIDATION_TIMEOUT_SECONDS)) {
                closeQuietly(connection);
                connection = DriverManager.getConnection(url, user, password);
            }
            return wrap(connection);
        } catch (SQLException | RuntimeException e) {
            permits.release();
            throw e;
        }
    }

    /** Сколько соединений сейчас свободно — для наблюдения и тестов. */
    public int idleCount() {
        return idle.size();
    }

    public int maxSize() {
        return maxSize;
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        Connection connection;
        while ((connection = idle.poll()) != null) {
            closeQuietly(connection);
        }
    }

    /**
     * Обёртка, у которой {@code close()} возвращает соединение в пул.
     * Остальные методы делегируются реальному соединению.
     */
    private Connection wrap(Connection target) {
        AtomicBoolean returned = new AtomicBoolean(false);

        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "close" -> {
                            if (returned.compareAndSet(false, true)) {
                                release(target);
                            }
                            return null;
                        }
                        case "isClosed" -> {
                            return returned.get() || closed.get();
                        }
                        case "toString" -> {
                            return "PooledConnection[" + target + "]";
                        }
                        case "hashCode" -> {
                            return System.identityHashCode(proxy);
                        }
                        case "equals" -> {
                            return proxy == args[0];
                        }
                        default -> {
                            try {
                                return method.invoke(target, args);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                        }
                    }
                });
    }

    private void release(Connection connection) {
        if (closed.get() || !idle.offer(connection)) {
            closeQuietly(connection);
        }
        permits.release();
    }

    private static void closeQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException ignored) {
            // закрываем в фоне: сообщить об этом уже некому
        }
    }
}

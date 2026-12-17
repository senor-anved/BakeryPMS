package org.bakery.favorite.core.users;

import java.util.Objects;

/**
 * Пользователь системы.
 *
 * <p>Класс неизменяемый: id и логин не меняются после создания. Пароль хранится
 * только в виде хеша и никогда не попадает в {@link #toString()}.
 */
public final class User {

    private final long id;
    private final String username;
    private final String passwordHash;
    private final Role role;

    public User(long id, String username, String passwordHash, Role role) {
        if (id <= 0) {
            throw new IllegalArgumentException("Id должен быть положительным: " + id);
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Логин не может быть пустым");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Хеш пароля не может быть пустым");
        }
        this.id = id;
        this.username = username.strip();
        this.passwordHash = passwordHash;
        this.role = Objects.requireNonNull(role, "Роль не указана");
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    /** Пользователи равны, если совпадает id. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof User user && id == user.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", username='" + username + "', role=" + role + "}";
    }
}

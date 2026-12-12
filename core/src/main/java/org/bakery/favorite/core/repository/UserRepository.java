package org.bakery.favorite.core.repository;

import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.users.User;
import org.bakery.favorite.core.users.Role;

import java.util.List;
import java.util.Optional;

/**
 * Порт хранения пользователей.
 *
 * <p>Пароль передаётся уже хешем: открытый пароль через порт не ходит.
 */
public interface UserRepository {

    /** Найти пользователя по логину (точное совпадение). */
    Optional<User> findByUsername(String username);

    /** Найти пользователя по id. */
    Optional<User> findById(long id);

    /** Создать пользователя; id выдаёт хранилище. */
    User create(String username, String passwordHash, Role role);

    /** Все пользователи; порядок не гарантируется. */
    List<User> findAll();

    /**
     * Сменить хеш пароля. Старый пароль проверяется вызывающим кодом:
     * порт получает уже готовый хеш.
     *
     * @throws EntityNotFoundException если пользователя с таким id нет
     */
    void updatePassword(long id, String passwordHash);
}

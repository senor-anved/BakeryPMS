package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.users.User;
import org.bakery.favorite.core.security.PasswordHasher;
import org.bakery.favorite.core.users.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostgresUserRepositoryTest {

    private PostgresUserRepository repository;

    @BeforeEach
    void setUp() {
        ConnectionFactory factory = TestDatabase.factoryOrSkip();
        TestDatabase.prepare(factory);
        repository = new PostgresUserRepository(factory);
    }

    @Test
    @DisplayName("создание выдаёт id и сохраняет роль и хеш")
    void createAssignsId() {
        String hash = PasswordHasher.hash("s3cret");

        User user = repository.create("ivan", hash, Role.BAKER);

        assertTrue(user.getId() > 0);
        assertEquals("ivan", user.getUsername());
        assertEquals(Role.BAKER, user.getRole());
        assertEquals(hash, user.getPasswordHash());
    }

    @Test
    @DisplayName("поиск по логину возвращает сохранённого пользователя")
    void findByUsername() {
        repository.create("ivan", PasswordHasher.hash("s3cret"), Role.STOREKEEPER);

        User found = repository.findByUsername("ivan").orElseThrow();

        assertEquals(Role.STOREKEEPER, found.getRole());
        assertTrue(PasswordHasher.matches("s3cret", found.getPasswordHash()));
        assertFalse(repository.findByUsername("petr").isPresent());
    }

    @Test
    @DisplayName("повтор логина отвергается")
    void duplicateUsernameRejected() {
        repository.create("ivan", PasswordHasher.hash("s3cret"), Role.BAKER);

        DuplicateNameException error = assertThrows(DuplicateNameException.class,
                () -> repository.create("ivan", PasswordHasher.hash("other"), Role.ADMIN));
        assertEquals("Пользователь", error.getEntityType());
    }

    @Test
    @DisplayName("findAll возвращает всех пользователей")
    void findAll() {
        repository.create("ivan", PasswordHasher.hash("a"), Role.BAKER);
        repository.create("petr", PasswordHasher.hash("b"), Role.ADMIN);

        assertEquals(2, repository.findAll().size());
    }
}

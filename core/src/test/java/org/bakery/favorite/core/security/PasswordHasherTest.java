package org.bakery.favorite.core.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    @DisplayName("хеш подходит к своему паролю и не подходит к чужому")
    void hashAndMatch() {
        String stored = PasswordHasher.hash("s3cret");

        assertTrue(PasswordHasher.matches("s3cret", stored));
        assertFalse(PasswordHasher.matches("s3cret ", stored));
        assertFalse(PasswordHasher.matches("other", stored));
    }

    @Test
    @DisplayName("одинаковые пароли дают разные хеши из-за соли")
    void saltIsRandom() {
        String first = PasswordHasher.hash("s3cret");
        String second = PasswordHasher.hash("s3cret");

        assertNotEquals(first, second);
        assertTrue(PasswordHasher.matches("s3cret", first));
        assertTrue(PasswordHasher.matches("s3cret", second));
    }

    @Test
    @DisplayName("формат строки с параметрами сохранён рядом с хешем")
    void formatContainsParameters() {
        String stored = PasswordHasher.hash("s3cret");

        String[] parts = stored.split("\\$");
        assertTrue(parts.length == 4);
        assertTrue(parts[0].equals("pbkdf2"));
        assertTrue(Integer.parseInt(parts[1]) >= 100_000);
    }

    @Test
    @DisplayName("испорченная или чужая строка не принимается")
    void malformedStoredRejected() {
        assertFalse(PasswordHasher.matches("s3cret", null));
        assertFalse(PasswordHasher.matches("s3cret", ""));
        assertFalse(PasswordHasher.matches("s3cret", "s3cret"));
        assertFalse(PasswordHasher.matches("s3cret", "pbkdf2$1000$нет-base64$нет-base64"));
        assertFalse(PasswordHasher.matches(null, PasswordHasher.hash("s3cret")));
    }
}

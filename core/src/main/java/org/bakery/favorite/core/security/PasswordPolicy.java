package org.bakery.favorite.core.security;

/**
 * Требования к паролю при смене и сбросе.
 *
 * <p>Минимум — длина: сложность и словарные проверки здесь не делаем, для
 * учебного проекта это была бы имитация защиты. Но правило одно и то же
 * на всех страницах, поэтому живёт в одном месте.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;

    private PasswordPolicy() {
        throw new AssertionError("утилитарный класс");
    }

    public static void validate(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            throw new IllegalArgumentException(
                    "Пароль должен быть не короче " + MIN_LENGTH + " символов");
        }
    }
}

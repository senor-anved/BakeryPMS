package org.bakery.favorite.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * CSRF-токен: случайная строка, привязанная к сессии.
 *
 * <p>Смысл: чужой сайт может заставить браузер отправить POST на наш адрес
 * (сессионная cookie уйдёт автоматически), но прочитать нашу страницу и узнать
 * токен он не может из-за same-origin policy. Без токена запрос отвергается.
 */
final class Csrf {

    static final String SESSION_ATTRIBUTE = "csrfToken";
    static final String REQUEST_ATTRIBUTE = "csrf";
    static final String PARAMETER = "csrf";

    private static final int TOKEN_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Csrf() {
    }

    /** Токен сессии; создаётся при первом обращении и дальше не меняется. */
    static String token(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTRIBUTE, token);
        return token;
    }

    /** Совпадает ли токен из формы с токеном сессии (сравнение за постоянное время). */
    static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object expected = session.getAttribute(SESSION_ATTRIBUTE);
        String actual = request.getParameter(PARAMETER);
        if (!(expected instanceof String expectedToken) || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}

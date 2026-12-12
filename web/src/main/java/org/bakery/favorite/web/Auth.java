package org.bakery.favorite.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.bakery.favorite.core.users.User;
import org.bakery.favorite.core.users.Role;

/** Доступ к текущему пользователю и проверка ролей. */
final class Auth {

    static final String USER_ATTRIBUTE = "currentUser";

    private Auth() {
    }

    static User currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        return (User) session.getAttribute(USER_ATTRIBUTE);
    }

    /**
     * Требовать одну из ролей. Проверка намеренно бросает исключение:
     * её ловит общий {@code catch (RuntimeException)} сервлета, и страница
     * показывает понятный текст вместо 403 без объяснений.
     */
    static void requireAny(HttpServletRequest request, Role... roles) {
        User user = currentUser(request);
        if (user == null) {
            throw new SecurityException("Требуется вход в систему");
        }
        for (Role role : roles) {
            if (role == user.getRole()) {
                return;
            }
        }
        throw new SecurityException("Недостаточно прав для этой операции");
    }
}

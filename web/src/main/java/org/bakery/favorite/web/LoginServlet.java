package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.users.User;
import org.bakery.favorite.core.security.PasswordHasher;

import java.io.IOException;
import java.util.Optional;

/** Вход в систему: форма и проверка пароля. */
public class LoginServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (Auth.currentUser(request) != null) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }

        String username = request.getParameter("username");
        String password = request.getParameter("password");
        Optional<User> user = username == null
                ? Optional.empty()
                : app.userRepository().findByUsername(username.strip());

        if (user.isPresent() && PasswordHasher.matches(password, user.get().getPasswordHash())) {
            // Защита от session fixation: идентификатор сессии, выданный до входа,
            // не должен действовать после аутентификации.
            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute(Auth.USER_ATTRIBUTE, user.get());
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        // Одна и та же фраза для «нет такого логина» и «неверный пароль»:
        // иначе страница подсказывает, какие логины существуют.
        request.setAttribute("error", "Неверный логин или пароль");
        request.setAttribute("username", username);
        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }
}

package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.security.PasswordHasher;
import org.bakery.favorite.core.security.PasswordPolicy;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.users.User;

import java.io.IOException;

/**
 * Открытая регистрация. Роль всегда BAKER: выдавать себе MANAGER или ADMIN
 * через публичную форму нельзя, повышенные роли назначает администратор.
 */
public class RegisterServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (Auth.currentUser(request) != null) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }

        try {
            String username = FormValues.text(request.getParameter("username"), "логин");
            String password = request.getParameter("password");
            String confirm = request.getParameter("confirm");

            PasswordPolicy.validate(password);
            if (!password.equals(confirm)) {
                throw new IllegalArgumentException("Пароль и повтор не совпадают");
            }

            User user;
            try {
                user = app.userRepository().create(username, PasswordHasher.hash(password), Role.BAKER);
            } catch (DuplicateNameException e) {
                throw new IllegalArgumentException("Логин «" + username + "» уже занят");
            }

            HttpSession session = request.getSession(true);
            request.changeSessionId();
            session.setAttribute(Auth.USER_ATTRIBUTE, user);

            Flash.success(request, "Добро пожаловать, " + user.getUsername()
                    + ". Ваша роль: " + user.getRole().getTitle());
            response.sendRedirect(request.getContextPath() + "/");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("username", request.getParameter("username"));
            request.getRequestDispatcher("/WEB-INF/views/register.jsp")
                    .forward(request, response);
        }
    }
}

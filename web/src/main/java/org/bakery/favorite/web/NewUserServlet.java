package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.security.PasswordHasher;
import org.bakery.favorite.core.security.PasswordPolicy;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.users.User;

import java.io.IOException;

/**
 * Создание пользователя администратором: логин, роль, пароль.
 *
 * <p>В отличие от открытой регистрации, здесь роль выбирается — иначе
 * повышать пользователей было бы некому.
 */
public class NewUserServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }
        try {
            Auth.requireAny(request, Role.ADMIN);
            showForm(request, response);
        } catch (SecurityException e) {
            showForbidden(request, response, e.getMessage());
        }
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
            Auth.requireAny(request, Role.ADMIN);

            String username = FormValues.text(request.getParameter("username"), "логин");
            Role role = parseRole(request.getParameter("role"));
            String password = request.getParameter("password");
            String confirm = request.getParameter("confirm");

            PasswordPolicy.validate(password);
            if (!password.equals(confirm)) {
                throw new IllegalArgumentException("Пароль и повтор не совпадают");
            }

            User created;
            try {
                created = app.userRepository().create(username,
                        PasswordHasher.hash(password), role);
            } catch (DuplicateNameException e) {
                throw new IllegalArgumentException("Логин «" + username + "» уже занят");
            }

            Flash.success(request, "Создан пользователь «" + created.getUsername()
                    + "» с ролью " + created.getRole().getTitle());
            response.sendRedirect(request.getContextPath() + "/users");
        } catch (SecurityException e) {
            showForbidden(request, response, e.getMessage());
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("username", request.getParameter("username"));
            request.setAttribute("selectedRole", request.getParameter("role"));
            showForm(request, response);
        }
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("roles", Role.values());
        request.getRequestDispatcher("/WEB-INF/views/new-user.jsp")
                .forward(request, response);
    }

    private static Role parseRole(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Выберите роль");
        }
        try {
            return Role.valueOf(raw);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Неизвестная роль: " + raw);
        }
    }
}

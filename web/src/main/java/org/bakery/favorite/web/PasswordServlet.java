package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.security.PasswordHasher;
import org.bakery.favorite.core.security.PasswordPolicy;
import org.bakery.favorite.core.users.User;

import java.io.IOException;

/**
 * Смена собственного пароля: текущий, новый, повтор.
 *
 * <p>Текущий пароль обязателен: без него чужой человек, получивший доступ
 * к открытой сессии, сменил бы пароль и забрал учётную запись.
 */
public class PasswordServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (Auth.currentUser(request) == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.getRequestDispatcher("/WEB-INF/views/password.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }

        User user = Auth.currentUser(request);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        try {
            String current = request.getParameter("current");
            String newPassword = request.getParameter("newPassword");
            String confirm = request.getParameter("confirm");

            if (!PasswordHasher.matches(current, user.getPasswordHash())) {
                throw new IllegalArgumentException("Текущий пароль неверен");
            }
            PasswordPolicy.validate(newPassword);
            if (!newPassword.equals(confirm)) {
                throw new IllegalArgumentException("Новый пароль и повтор не совпадают");
            }
            if (PasswordHasher.matches(newPassword, user.getPasswordHash())) {
                throw new IllegalArgumentException("Новый пароль совпадает с текущим");
            }

            String hash = PasswordHasher.hash(newPassword);
            app.userRepository().updatePassword(user.getId(), hash);

            // новая сессия для новых данных: старый идентификатор не должен действовать
            request.changeSessionId();
            request.getSession().setAttribute(Auth.USER_ATTRIBUTE,
                    new User(user.getId(), user.getUsername(), hash, user.getRole()));

            Flash.success(request, "Пароль изменён");
            response.sendRedirect(request.getContextPath() + "/");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/password.jsp")
                    .forward(request, response);
        }
    }
}

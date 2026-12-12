package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.security.PasswordHasher;
import org.bakery.favorite.core.security.PasswordPolicy;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.users.User;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

/**
 * Управление пользователями: только для ADMIN.
 *
 * <p>GET — список, POST {@code /users/reset} — сброс пароля выбранному
 * пользователю. Текущий пароль при сбросе не спрашивается: администратор
 * и так может всё, а требование «введите чужой пароль» бессмысленно.
 */
public class UsersServlet extends AppServlet {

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
            showList(app, request, response);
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

            long id = FormValues.id(request.getParameter("id"), "пользователь");
            String newPassword = request.getParameter("newPassword");
            PasswordPolicy.validate(newPassword);

            User user = app.userRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Пользователь", id));
            app.userRepository().updatePassword(id, PasswordHasher.hash(newPassword));

            Flash.success(request, "Пароль пользователя «" + user.getUsername() + "» сброшен");
            response.sendRedirect(request.getContextPath() + "/users");
        } catch (SecurityException e) {
            showForbidden(request, response, e.getMessage());
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            showList(app, request, response);
        }
    }

    private void showList(Application app, HttpServletRequest request,
                          HttpServletResponse response) throws ServletException, IOException {
        List<UserView> rows = app.userRepository().findAll().stream()
                .sorted(Comparator.comparingLong(User::getId))
                .map(UserView::from)
                .toList();
        request.setAttribute("rows", rows);
        request.getRequestDispatcher("/WEB-INF/views/users.jsp").forward(request, response);
    }

    private void showForbidden(HttpServletRequest request, HttpServletResponse response,
                               String message) throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.setAttribute("message", message);
        request.getRequestDispatcher("/WEB-INF/views/access-denied.jsp")
                .forward(request, response);
    }
}

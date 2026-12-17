package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.UnitType;

import java.io.IOException;

/**
 * Добавление сырья: GET показывает форму, POST создаёт запись.
 *
 * <p>После успеха — редирект на список (Post/Redirect/Get): иначе F5 повторил бы
 * создание и упал бы на уникальности названия.
 */
public class NewIngredientServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
            request.getRequestDispatcher("/WEB-INF/views/new-ingredient.jsp").forward(request, response);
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

        String name = request.getParameter("name");
        String unit = request.getParameter("unit");

        try {
            Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
            if (unit == null || unit.isBlank()) {
                throw new IllegalArgumentException("Выберите вид величины");
            }
            UnitType unitType = UnitType.valueOf(unit);
            Ingredient saved = app.ingredientRepository().save(new Ingredient(name, unitType));
            Flash.success(request, "Добавлено: " + saved.getName());
            response.sendRedirect(request.getContextPath() + "/ingredients");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("name", name);
            request.setAttribute("unit", unit);
            request.getRequestDispatcher("/WEB-INF/views/new-ingredient.jsp")
                    .forward(request, response);
        }
    }
}

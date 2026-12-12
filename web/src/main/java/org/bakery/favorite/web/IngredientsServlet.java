package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.model.Ingredient;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

/** Список сырья со склада. */
public class IngredientsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = (Application) getServletContext().getAttribute(Application.ATTRIBUTE);
        if (app == null) {
            showStartupError(request, response);
            return;
        }

        List<IngredientView> rows = app.ingredientRepository().findAll().stream()
                .sorted(Comparator.comparingLong(Ingredient::getId))
                .map(ingredient -> new IngredientView(
                        ingredient.getId(),
                        ingredient.getName(),
                        Quantity.format(ingredient.getUnitType(), ingredient.getStock())))
                .toList();

        request.setAttribute("rows", rows);
        request.getRequestDispatcher("/WEB-INF/views/ingredients.jsp").forward(request, response);
    }

    private void showStartupError(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Object error = getServletContext().getAttribute(Application.STARTUP_ERROR);
        request.setAttribute("message", error == null
                ? "База данных не подключена"
                : error);
        request.getRequestDispatcher("/WEB-INF/views/db-error.jsp").forward(request, response);
    }
}

package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Ingredient;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

/**
 * Приём и списание сырья. Один сервлет на две операции: путь
 * {@code /ingredients/receive} или {@code /ingredients/writeoff} решает,
 * что делать.
 */
public class StockServlet extends AppServlet {

    private static final String RECEIVE_PATH = "/ingredients/receive";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }
        showForm(app, request, response);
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
            long id = parseId(request.getParameter("id"));
            Ingredient ingredient = app.ingredientRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Сырьё", id));
            long amount = Quantity.parse(ingredient.getUnitType(), request.getParameter("amount"));

            if (isReceive(request)) {
                app.inventoryService().receiveIngredient(id, amount);
            } else {
                app.inventoryService().writeOffIngredient(id, amount);
            }
            response.sendRedirect(request.getContextPath() + "/ingredients");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("selectedId", request.getParameter("id"));
            request.setAttribute("amount", request.getParameter("amount"));
            showForm(app, request, response);
        }
    }

    private void showForm(Application app, HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<IngredientView> rows = app.ingredientRepository().findAll().stream()
                .sorted(Comparator.comparingLong(Ingredient::getId))
                .map(ingredient -> new IngredientView(
                        ingredient.getId(),
                        ingredient.getName(),
                        Quantity.format(ingredient.getUnitType(), ingredient.getStock())))
                .toList();

        request.setAttribute("rows", rows);
        request.setAttribute("op", isReceive(request) ? "receive" : "writeoff");
        request.setAttribute("title", isReceive(request) ? "Принять сырьё" : "Списать сырьё");
        request.getRequestDispatcher("/WEB-INF/views/stock-form.jsp")
                .forward(request, response);
    }

    private boolean isReceive(HttpServletRequest request) {
        return RECEIVE_PATH.equals(request.getServletPath());
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Выберите сырьё из списка");
        }
    }
}

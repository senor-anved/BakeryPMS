package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Список сырья со склада. */
public class IngredientsServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }
        request.setAttribute("rows", IngredientView.load(app.ingredientRepository()));
        request.getRequestDispatcher("/WEB-INF/views/ingredients.jsp").forward(request, response);
    }
}

package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Создание техкарты: изделие и несколько строк состава.
 *
 * <p>Строки приходят двумя массивами параметров — {@code ingredient} и
 * {@code quantity}; пустые строки пропускаются, чтобы пользователь мог
 * оставить лишние поля незаполненными.
 */
public class NewTechCardServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }
        try {
            Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
            showForm(app, request, response);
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
            Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
            long productId = FormValues.id(request.getParameter("productId"), "изделие");
            Product product = app.productRepository().findById(productId)
                    .orElseThrow(() -> new EntityNotFoundException("Изделие", productId));

            TechCard card = new TechCard(product);
            addItems(app, card, request);

            if (card.isEmpty()) {
                throw new IllegalStateException("Добавьте хотя бы одну строку состава");
            }

            app.techCardRepository().save(card);
            Flash.success(request, "Техкарта сохранена: " + product.getName());
            response.sendRedirect(request.getContextPath() + "/techcards");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("selectedProduct", request.getParameter("productId"));
            showForm(app, request, response);
        }
    }

    private static void addItems(Application app, TechCard card, HttpServletRequest request) {
        String[] ingredients = request.getParameterValues("ingredient");
        String[] quantities = request.getParameterValues("quantity");
        if (ingredients == null || quantities == null) {
            return;
        }

        for (int i = 0; i < ingredients.length && i < quantities.length; i++) {
            String ingredientId = ingredients[i];
            String quantity = quantities[i];
            if (ingredientId == null || ingredientId.isBlank()
                    || quantity == null || quantity.isBlank()) {
                continue;
            }

            long id = Long.parseLong(ingredientId);
            Ingredient ingredient = app.ingredientRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Сырьё", id));
            card.addItem(ingredient, Quantity.parse(ingredient.getUnitType(), quantity));
        }
    }

    private void showForm(Application app, HttpServletRequest request,
                          HttpServletResponse response) throws ServletException, IOException {
        Set<Long> productsWithCard = app.techCardRepository().findAll().stream()
                .map(card -> card.getProduct().getId())
                .collect(Collectors.toSet());

        List<Product> freeProducts = app.productRepository().findAll().stream()
                .filter(product -> !productsWithCard.contains(product.getId()))
                .sorted(Comparator.comparingLong(Product::getId))
                .toList();

        List<Ingredient> ingredients = app.ingredientRepository().findAll().stream()
                .sorted(Comparator.comparingLong(Ingredient::getId))
                .toList();

        request.setAttribute("products", freeProducts);
        request.setAttribute("ingredients", ingredients);
        request.getRequestDispatcher("/WEB-INF/views/new-techcard.jsp")
                .forward(request, response);
    }
}

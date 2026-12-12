package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.TechCard;

import java.io.IOException;

/**
 * Удаление сырья из справочника. Как и остальные удаления — только POST.
 *
 * <p>Сырьё, входящее в техкарту, удалить нельзя: иначе рецепт остался бы
 * со ссылкой на несуществующую запись. Сначала нужно удалить техкарту.
 */
public class DeleteIngredientServlet extends AppServlet {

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
            long id = FormValues.id(request.getParameter("id"), "сырьё");
            Ingredient ingredient = app.ingredientRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Сырьё", id));

            if (isUsedInTechCard(app, id)) {
                throw new IllegalStateException("Сырьё «" + ingredient.getName()
                        + "» входит в техкарту: сначала удалите техкарту");
            }

            app.ingredientRepository().deleteById(id);
            Flash.success(request, "Удалено: " + ingredient.getName());
            response.sendRedirect(request.getContextPath() + "/ingredients");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("rows", IngredientView.load(app.ingredientRepository()));
            request.getRequestDispatcher("/WEB-INF/views/ingredients.jsp")
                    .forward(request, response);
        }
    }

    private static boolean isUsedInTechCard(Application app, long ingredientId) {
        for (TechCard card : app.techCardRepository().findAll()) {
            boolean used = card.getItems().stream()
                    .anyMatch(item -> item.getIngredient().getId().equals(ingredientId));
            if (used) {
                return true;
            }
        }
        return false;
    }
}

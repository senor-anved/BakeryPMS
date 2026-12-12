package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.TechCard;

import java.io.IOException;

/**
 * Удаление техкарты. Только POST: удаление по GET-ссылке могло бы сработать
 * от случайного обновления страницы.
 */
public class DeleteTechCardServlet extends AppServlet {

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
            long id = FormValues.id(request.getParameter("id"), "техкарта");
            TechCard card = app.techCardRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Техкарта", id));

            app.techCardRepository().deleteById(id);
            Flash.success(request, "Техкарта удалена: " + card.getProduct().getName());
            response.sendRedirect(request.getContextPath() + "/techcards");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("cards", TechCardView.load(app.techCardRepository()));
            request.getRequestDispatcher("/WEB-INF/views/techcards.jsp")
                    .forward(request, response);
        }
    }
}

package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
            long id = parseId(request.getParameter("id"));
            TechCard card = app.techCardRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Техкарта", id));

            app.techCardRepository().deleteById(id);
            response.sendRedirect(request.getContextPath() + "/techcards");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("cards", TechCardView.load(app.techCardRepository()));
            request.getRequestDispatcher("/WEB-INF/views/techcards.jsp")
                    .forward(request, response);
        }
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Не указана техкарта");
        }
    }
}

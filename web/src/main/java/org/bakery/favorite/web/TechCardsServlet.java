package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Список техкарт с составом. */
public class TechCardsServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }
        request.setAttribute("cards", TechCardView.load(app.techCardRepository()));
        request.getRequestDispatcher("/WEB-INF/views/techcards.jsp").forward(request, response);
    }
}

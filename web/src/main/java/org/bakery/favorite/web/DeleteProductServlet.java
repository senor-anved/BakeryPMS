package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;

import java.io.IOException;
import java.util.Optional;

/**
 * Удаление изделия из справочника — «снято с производства».
 *
 * <p>Только POST: удаление по GET-ссылке мог бы случайно вызвать обходчик
 * или обновление страницы. Изделие с остатком удалить нельзя: сначала
 * списание брака — иначе «удаление» превратилось бы в способ убрать остаток
 * и заодно потерять техкарту.
 */
public class DeleteProductServlet extends AppServlet {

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
            Product product = app.productRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Изделие", id));

            if (product.getStock() > 0) {
                throw new IllegalStateException("На складе " + product.getStock()
                        + " шт «" + product.getName() + "»: сначала спишите остаток");
            }

            Optional<TechCard> card = app.techCardRepository().findByProductId(id);
            card.ifPresent(techCard -> app.techCardRepository().deleteById(techCard.getId()));

            app.productRepository().deleteById(id);
            response.sendRedirect(request.getContextPath() + "/products");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("rows", ProductView.load(app.productRepository()));
            request.getRequestDispatcher("/WEB-INF/views/products.jsp")
                    .forward(request, response);
        }
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Не указано изделие");
        }
    }
}

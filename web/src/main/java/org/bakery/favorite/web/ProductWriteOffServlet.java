package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Product;

import java.io.IOException;

/**
 * Списание готовой продукции (брак, порча). Остаток уменьшается,
 * изделие и техкарта остаются — в отличие от удаления.
 */
public class ProductWriteOffServlet extends AppServlet {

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
            long count = parseCount(request.getParameter("count"));
            app.productRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Изделие", id));
            app.inventoryService().writeOffProduct(id, count);
            response.sendRedirect(request.getContextPath() + "/products");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("selectedId", request.getParameter("id"));
            request.setAttribute("count", request.getParameter("count"));
            showForm(app, request, response);
        }
    }

    private void showForm(Application app, HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("rows", ProductView.load(app.productRepository()));
        request.getRequestDispatcher("/WEB-INF/views/product-writeoff.jsp")
                .forward(request, response);
    }

    private static long parseId(String raw) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Выберите изделие из списка");
        }
    }

    private static long parseCount(String raw) {
        long count;
        try {
            count = Long.parseLong(raw == null ? "" : raw.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Количество должно быть целым числом");
        }
        if (count <= 0) {
            throw new IllegalArgumentException("Количество должно быть положительным: " + count);
        }
        return count;
    }
}

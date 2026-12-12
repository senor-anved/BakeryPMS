package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.service.BakeResult;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

/**
 * Выпечка партии. После успеха результат кладётся в сессию и делается редирект
 * на страницу результата: F5 не должен печь второй раз.
 */
public class BakeServlet extends AppServlet {

    static final String RESULT_ATTRIBUTE = "bakeResult";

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
            long productId = Long.parseLong(request.getParameter("productId"));
            long count = parseCount(request.getParameter("count"));

            BakeResult result = app.bakeService().bake(productId, count);
            request.getSession().setAttribute(RESULT_ATTRIBUTE, BakeView.from(result));
            response.sendRedirect(request.getContextPath() + "/bake/result");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("selectedProduct", request.getParameter("productId"));
            request.setAttribute("count", request.getParameter("count"));
            showForm(app, request, response);
        }
    }

    private void showForm(Application app, HttpServletRequest request,
                          HttpServletResponse response) throws ServletException, IOException {
        List<Product> products = app.productRepository().findAll().stream()
                .sorted(Comparator.comparingLong(Product::getId))
                .toList();
        request.setAttribute("products", products);
        request.getRequestDispatcher("/WEB-INF/views/bake.jsp").forward(request, response);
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

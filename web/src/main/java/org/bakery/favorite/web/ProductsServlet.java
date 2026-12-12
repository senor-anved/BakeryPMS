package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Список изделий. */
public class ProductsServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Application app = application();
        if (app == null) {
            showDbError(request, response);
            return;
        }
        request.setAttribute("rows", ProductView.load(app.productRepository()));
        request.getRequestDispatcher("/WEB-INF/views/products.jsp").forward(request, response);
    }
}

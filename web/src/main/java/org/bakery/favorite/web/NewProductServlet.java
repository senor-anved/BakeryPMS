package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.users.Role;
import org.bakery.favorite.core.model.Product;

import java.io.IOException;

/** Добавление изделия в справочник. */
public class NewProductServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
            request.getRequestDispatcher("/WEB-INF/views/new-product.jsp").forward(request, response);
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

        String name = request.getParameter("name");
        try {
            Auth.requireAny(request, Role.ADMIN, Role.MANAGER);
            Product saved = app.productRepository().save(new Product(name));
            Flash.success(request, "Добавлено: " + saved.getName());
            response.sendRedirect(request.getContextPath() + "/products");
        } catch (RuntimeException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("name", name);
            request.getRequestDispatcher("/WEB-INF/views/new-product.jsp")
                    .forward(request, response);
        }
    }
}

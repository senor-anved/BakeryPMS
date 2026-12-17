package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bakery.favorite.core.users.Role;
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
        try {
            Auth.requireAny(request, Role.ADMIN, Role.STOREKEEPER);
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
            Auth.requireAny(request, Role.ADMIN, Role.STOREKEEPER);
            long id = FormValues.id(request.getParameter("id"), "изделие");
            long count = FormValues.positive(request.getParameter("count"), "Количество");
            app.productRepository().findById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Изделие", id));
            Product saved = app.inventoryService().writeOffProduct(id, count);
            Flash.success(request, "Списано: " + saved.getName() + " — " + count + " шт");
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
}

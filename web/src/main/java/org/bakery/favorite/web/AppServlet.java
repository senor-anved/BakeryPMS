package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Общая часть страниц: доступ к собранному {@link Application} и показ ошибки
 * «база не подключена».
 */
public abstract class AppServlet extends HttpServlet {

    protected Application application() {
        return (Application) getServletContext().getAttribute(Application.ATTRIBUTE);
    }

    protected void showDbError(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Object error = getServletContext().getAttribute(Application.STARTUP_ERROR);
        request.setAttribute("message", error == null ? "База данных не подключена" : error);
        request.getRequestDispatcher("/WEB-INF/views/db-error.jsp").forward(request, response);
    }
}

package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Проверочная страница: доказывает, что сервлет, JSP и forward работают.
 * Настоящие страницы появятся следующими шагами.
 */
public class HelloServlet extends HttpServlet {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("now", LocalDateTime.now().format(FORMAT));
        request.getRequestDispatcher("/WEB-INF/views/hello.jsp").forward(request, response);
    }
}

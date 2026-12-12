package org.bakery.favorite.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Проверка CSRF-токена на всех POST и выдача токена страницам.
 *
 * <p>Проверка живёт в фильтре, а не в сервлетах: новая форма не сможет
 * случайно остаться без защиты — её POST просто не пройдёт.
 */
public class CsrfFilter implements Filter {

    private static final String POST = "POST";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)) {
            chain.doFilter(request, response);
            return;
        }

        // страницам нужен токен для скрытого поля; сессия создаётся и на форме входа
        httpRequest.setAttribute(Csrf.REQUEST_ATTRIBUTE, Csrf.token(httpRequest.getSession(true)));

        if (POST.equalsIgnoreCase(httpRequest.getMethod()) && !Csrf.isValid(httpRequest)) {
            httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
            httpRequest.setAttribute("message",
                    "Форма устарела или пришла из чужого источника. "
                            + "Обновите страницу и повторите действие.");
            httpRequest.getRequestDispatcher("/WEB-INF/views/access-denied.jsp")
                    .forward(request, response);
            return;
        }

        chain.doFilter(request, response);
    }
}

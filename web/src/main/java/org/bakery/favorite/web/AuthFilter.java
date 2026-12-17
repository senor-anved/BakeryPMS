package org.bakery.favorite.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Закрывает все страницы, кроме входа, выхода и статики.
 *
 * <p>Открытые адреса перечислены явно: добавили страницу — она по умолчанию
 * защищена. Обратный подход («защитить только эти») однажды забывают обновить,
 * и данные оказываются на виду.
 */
public class AuthFilter implements Filter {

    private static final List<String> OPEN_PATHS = List.of("/login", "/logout", "/register");
    private static final String STATIC_PREFIX = "/css/";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)) {
            chain.doFilter(request, response);
            return;
        }

        String path = httpRequest.getRequestURI()
                .substring(httpRequest.getContextPath().length());

        boolean open = OPEN_PATHS.contains(path) || path.startsWith(STATIC_PREFIX);
        if (open || Auth.currentUser(httpRequest) != null) {
            chain.doFilter(request, response);
            return;
        }

        httpResponse.sendRedirect(httpRequest.getContextPath() + "/login");
    }
}

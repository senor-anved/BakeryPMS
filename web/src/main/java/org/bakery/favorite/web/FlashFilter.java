package org.bakery.favorite.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Достаёт сообщение об успехе из сессии и отдаёт его странице один раз. */
public class FlashFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest httpRequest) {
            HttpSession session = httpRequest.getSession(false);
            if (session != null) {
                Object flash = session.getAttribute(Flash.ATTRIBUTE);
                if (flash != null) {
                    httpRequest.setAttribute("flash", flash);
                    session.removeAttribute(Flash.ATTRIBUTE);
                }
            }
        }
        chain.doFilter(request, response);
    }
}

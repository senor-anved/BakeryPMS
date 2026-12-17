package org.bakery.favorite.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.io.IOException;

/**
 * Кодировка по умолчанию для запросов и ответов.
 *
 * <p>Без этого параметры POST приходят в ISO-8859-1: русские названия сырья
 * превращаются в «ÐœÑƒÐºÐ°». Сервлеты читают параметры уже после фильтра,
 * поэтому фильтр должен срабатывать до них — он и висит на {@code /*}.
 */
public class EncodingFilter implements Filter {

    private static final String UTF_8 = "UTF-8";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding(UTF_8);
        response.setCharacterEncoding(UTF_8);
        chain.doFilter(request, response);
    }
}

package org.bakery.favorite.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Результат последней выпечки; после показа удаляется из сессии. */
public class BakeResultServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Object result = session == null ? null : session.getAttribute(BakeServlet.RESULT_ATTRIBUTE);
        if (session != null) {
            session.removeAttribute(BakeServlet.RESULT_ATTRIBUTE);
        }

        request.setAttribute("result", result);
        request.getRequestDispatcher("/WEB-INF/views/bake-result.jsp")
                .forward(request, response);
    }
}

package org.bakery.favorite.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Готовит приложение при старте контекста: открывает базу, применяет миграции
 * и складывает {@link Application} в {@code ServletContext}.
 *
 * <p>Если база недоступна, контекст не падает: ошибка запоминается, и страницы
 * показывают понятное сообщение вместо стека исключений.
 */
public class ApplicationListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        try {
            context.setAttribute(Application.ATTRIBUTE, Application.create());
            context.log("BakeryPMS: база подключена, миграции применены");
        } catch (RuntimeException e) {
            context.setAttribute(Application.STARTUP_ERROR, e.getMessage());
            context.log("BakeryPMS: не удалось открыть базу", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Object app = event.getServletContext().getAttribute(Application.ATTRIBUTE);
        if (app instanceof Application application) {
            application.close();
        }
    }
}

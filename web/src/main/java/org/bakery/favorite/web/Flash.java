package org.bakery.favorite.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Сообщение об успешной операции «один раз».
 *
 * <p>После POST мы делаем редирект (PRG), поэтому показать сообщение сразу
 * нельзя: браузер уйдёт на список. Кладём текст в сессию, а {@link FlashFilter}
 * переносит его в запрос следующего GET и удаляет — при F5 сообщение
 * не появится второй раз.
 */
final class Flash {

    static final String ATTRIBUTE = "flash";

    private Flash() {
    }

    static void success(HttpServletRequest request, String message) {
        request.getSession().setAttribute(ATTRIBUTE, message);
    }
}

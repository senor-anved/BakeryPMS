package org.bakery.favorite.web;

/**
 * Строка таблицы сырья для JSP: остаток уже отформатирован в человеческих
 * единицах, потому что EL не умеет вызывать статические методы вроде
 * {@code Quantity.format}.
 */
public record IngredientView(Long id, String name, String stockText) {
}

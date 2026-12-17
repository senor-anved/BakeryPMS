package org.bakery.favorite.web;

/** Строка состава для JSP: ингредиент и уже отформатированное количество. */
public record TechCardRow(String ingredientName, String quantityText) {
}

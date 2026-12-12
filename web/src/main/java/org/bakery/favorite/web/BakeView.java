package org.bakery.favorite.web;

import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.service.BakeResult;

import java.util.List;
import java.util.Map;

/** Итог выпечки для JSP. */
public record BakeView(String productName, long count, List<TechCardRow> used) {

    static BakeView from(BakeResult result) {
        List<TechCardRow> used = result.used().entrySet().stream()
                .map(BakeView::row)
                .toList();
        return new BakeView(result.product().getName(), result.count(), used);
    }

    private static TechCardRow row(Map.Entry<Ingredient, Long> entry) {
        Ingredient ingredient = entry.getKey();
        return new TechCardRow(ingredient.getName(),
                Quantity.format(ingredient.getUnitType(), entry.getValue()));
    }
}

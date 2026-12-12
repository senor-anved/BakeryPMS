package org.bakery.favorite.web;

import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.repository.IngredientRepository;

import java.util.Comparator;
import java.util.List;

/**
 * Строка таблицы сырья для JSP: остаток уже отформатирован в человеческих
 * единицах, потому что EL не умеет вызывать статические методы вроде
 * {@code Quantity.format}.
 */
public record IngredientView(Long id, String name, String stockText) {

    static List<IngredientView> load(IngredientRepository repository) {
        return repository.findAll().stream()
                .sorted(Comparator.comparingLong(Ingredient::getId))
                .map(ingredient -> new IngredientView(
                        ingredient.getId(),
                        ingredient.getName(),
                        Quantity.format(ingredient.getUnitType(), ingredient.getStock())))
                .toList();
    }
}

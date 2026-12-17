package org.bakery.favorite.core.service;

import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Итог выпечки партии: что испекли и сколько сырья на это ушло.
 *
 * <p>{@code used} хранится в порядке строк техкарты и в базовых единицах
 * (мг, мл, шт) — так же, как в модели.
 */
public record BakeResult(Product product, long count, Map<Ingredient, Long> used) {

    public BakeResult {
        Objects.requireNonNull(product, "product");
        Objects.requireNonNull(used, "used");
        if (count <= 0) {
            throw new IllegalArgumentException("Количество изделий должно быть положительным: " + count);
        }
        used = Collections.unmodifiableMap(new LinkedHashMap<>(used));
    }
}

package org.bakery.favorite.web;

import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.repository.ProductRepository;

import java.util.Comparator;
import java.util.List;

/**
 * Строки таблицы изделий для JSP: остаток уже в виде «2 шт».
 */
public record ProductView(Long id, String name, String stockText) {

    /** Загрузить строки в порядке id — общая логика списка и страниц действий. */
    static List<ProductView> load(ProductRepository repository) {
        return repository.findAll().stream()
                .sorted(Comparator.comparingLong(Product::getId))
                .map(product -> new ProductView(
                        product.getId(),
                        product.getName(),
                        product.getStock() + " шт"))
                .toList();
    }
}

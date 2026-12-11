package org.bakery.favorite.core.service;

import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.repository.IngredientRepository;
import org.bakery.favorite.core.repository.ProductRepository;

import java.util.Objects;

/**
 * Приём и списание со складов: сырья и готовой продукции.
 *
 * <p>Сервис не меняет остатки сам: изменение — это атомарная операция хранилища
 * ({@code receive}/{@code writeOff} порта), а не «прочитать — изменить — сохранить».
 * Иначе два одновременных поступления теряли бы одно из изменений, а два
 * одновременных списания могли увести остаток в минус.
 *
 * <p>Сервис остаётся точкой входа для интерфейса: в нём живут правила уровня
 * приложения (сейчас — только делегирование, дальше появятся проверки прав).
 */
public class InventoryService {

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;

    public InventoryService(IngredientRepository ingredientRepository,
                            ProductRepository productRepository) {
        this.ingredientRepository = Objects.requireNonNull(ingredientRepository, "ingredientRepository");
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
    }

    /** Принять сырьё на склад. Возвращает снимок после изменения. */
    public Ingredient receiveIngredient(long ingredientId, long amount) {
        return ingredientRepository.receive(ingredientId, amount);
    }

    /** Списать сырьё. При нехватке — {@code InsufficientStockException}, остаток не меняется. */
    public Ingredient writeOffIngredient(long ingredientId, long amount) {
        return ingredientRepository.writeOff(ingredientId, amount);
    }

    /** Принять готовую продукцию на склад. */
    public Product receiveProduct(long productId, long count) {
        return productRepository.receive(productId, count);
    }

    /** Списать готовую продукцию. При нехватке — {@code InsufficientStockException}. */
    public Product writeOffProduct(long productId, long count) {
        return productRepository.writeOff(productId, count);
    }
}

package org.bakery.favorite.core.service;

import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.repository.IngredientRepository;
import org.bakery.favorite.core.repository.ProductRepository;

import java.util.Objects;

/**
 * Приём и списание со складов: сырья и готовой продукции.
 *
 * <p>Зачем сервис, если у сущностей есть {@code receive} и {@code writeOff}:
 * изменение остатка состоит из двух шагов — поменять объект и сохранить его
 * через репозиторий. Если вызывающий код забудет второй шаг, в памяти это
 * останется незамеченным, а с PostgreSQL изменение просто потеряется.
 * Сервис делает оба шага за один вызов, поэтому забыть сохранение нельзя.
 */
public class InventoryService {

    private final IngredientRepository ingredientRepository;
    private final ProductRepository productRepository;

    public InventoryService(IngredientRepository ingredientRepository,
                            ProductRepository productRepository) {
        this.ingredientRepository = Objects.requireNonNull(ingredientRepository, "ingredientRepository");
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
    }

    /** Принять сырьё на склад. Возвращает сохранённый снимок. */
    public Ingredient receiveIngredient(long ingredientId, long amount) {
        Ingredient ingredient = requireIngredient(ingredientId);
        ingredient.receive(amount);
        return ingredientRepository.save(ingredient);
    }

    /** Списать сырьё со склада. При нехватке — {@code InsufficientStockException}, остаток не меняется. */
    public Ingredient writeOffIngredient(long ingredientId, long amount) {
        Ingredient ingredient = requireIngredient(ingredientId);
        ingredient.writeOff(amount);
        return ingredientRepository.save(ingredient);
    }

    /** Принять готовую продукцию на склад. */
    public Product receiveProduct(long productId, long count) {
        Product product = requireProduct(productId);
        product.receive(count);
        return productRepository.save(product);
    }

    /** Списать готовую продукцию со склада. При нехватке — {@code InsufficientStockException}. */
    public Product writeOffProduct(long productId, long count) {
        Product product = requireProduct(productId);
        product.writeOff(count);
        return productRepository.save(product);
    }

    private Ingredient requireIngredient(long id) {
        return ingredientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Сырьё", id));
    }

    private Product requireProduct(long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Изделие", id));
    }
}

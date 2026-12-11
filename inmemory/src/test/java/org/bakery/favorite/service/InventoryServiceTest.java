package org.bakery.favorite.service;

import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.UnitType;
import org.bakery.favorite.core.service.InventoryService;
import org.bakery.favorite.inmemory.InMemoryIngredientRepository;
import org.bakery.favorite.inmemory.InMemoryProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Сервис склада проверяется на настоящем in-memory хранилище: сервис живёт в core,
 * но его тесты лежат здесь, потому что core не должен зависеть от реализации хранилища.
 */
class InventoryServiceTest {

    private InMemoryIngredientRepository ingredients;
    private InMemoryProductRepository products;
    private InventoryService inventory;

    private Ingredient flour;
    private Product baguette;

    @BeforeEach
    void setUp() {
        ingredients = new InMemoryIngredientRepository();
        products = new InMemoryProductRepository();
        inventory = new InventoryService(ingredients, products);

        flour = ingredients.save(new Ingredient("Мука", UnitType.MASS));
        baguette = products.save(new Product("Багет"));
    }

    private long stockOf(Ingredient ingredient) {
        return ingredients.findById(ingredient.getId()).orElseThrow().getStock();
    }

    private long stockOf(Product product) {
        return products.findById(product.getId()).orElseThrow().getStock();
    }

    @Test
    @DisplayName("приём сырья увеличивает остаток в хранилище")
    void receiveIngredientIncreasesStock() {
        inventory.receiveIngredient(flour.getId(), 2_000_000);

        assertEquals(2_000_000, stockOf(flour));
    }

    @Test
    @DisplayName("поступления складываются")
    void receiveAccumulates() {
        inventory.receiveIngredient(flour.getId(), 1_000_000);
        inventory.receiveIngredient(flour.getId(), 500_000);

        assertEquals(1_500_000, stockOf(flour));
    }

    @Test
    @DisplayName("списание уменьшает остаток в хранилище")
    void writeOffIngredientDecreasesStock() {
        inventory.receiveIngredient(flour.getId(), 1_000_000);

        inventory.writeOffIngredient(flour.getId(), 300_000);

        assertEquals(700_000, stockOf(flour));
    }

    @Test
    @DisplayName("списание больше остатка ничего не меняет")
    void writeOffTooMuchLeavesStockUnchanged() {
        inventory.receiveIngredient(flour.getId(), 100_000);

        InsufficientStockException error = assertThrows(InsufficientStockException.class,
                () -> inventory.writeOffIngredient(flour.getId(), 200_000));

        assertEquals("Мука", error.getIngredientName());
        assertEquals(200_000, error.getRequired());
        assertEquals(100_000, error.getAvailable());
        assertEquals(100_000, stockOf(flour));
    }

    @Test
    @DisplayName("неизвестное сырьё — ошибка")
    void unknownIngredientRejected() {
        assertThrows(EntityNotFoundException.class, () -> inventory.receiveIngredient(999, 1000));
    }

    @Test
    @DisplayName("нулевое количество — ошибка модели, остаток не меняется")
    void nonPositiveAmountRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> inventory.receiveIngredient(flour.getId(), 0));
        assertEquals(0, stockOf(flour));
    }

    @Test
    @DisplayName("изделия принимаются и списываются так же, как сырьё")
    void productFlow() {
        inventory.receiveProduct(baguette.getId(), 10);
        inventory.writeOffProduct(baguette.getId(), 4);

        assertEquals(6, stockOf(baguette));

        assertThrows(InsufficientStockException.class,
                () -> inventory.writeOffProduct(baguette.getId(), 100));
        assertTrue(stockOf(baguette) == 6);
    }
}

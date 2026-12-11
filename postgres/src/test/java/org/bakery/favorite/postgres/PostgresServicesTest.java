package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.UnitType;
import org.bakery.favorite.core.service.BakeResult;
import org.bakery.favorite.core.service.BakeService;
import org.bakery.favorite.core.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Сквозная проверка: те же сервисы, что работали с памятью, работают с базой. */
class PostgresServicesTest {

    private PostgresIngredientRepository ingredients;
    private PostgresProductRepository products;
    private PostgresTechCardRepository cards;
    private InventoryService inventory;
    private BakeService bakery;

    private Ingredient flour;
    private Ingredient sugar;
    private Product baguette;

    @BeforeEach
    void setUp() {
        ConnectionFactory factory = TestDatabase.factoryOrSkip();
        TestDatabase.prepare(factory);

        ingredients = new PostgresIngredientRepository(factory);
        products = new PostgresProductRepository(factory);
        cards = new PostgresTechCardRepository(factory);
        inventory = new InventoryService(ingredients, products);
        bakery = new BakeService(ingredients, products, cards);

        flour = ingredients.save(new Ingredient("Мука", UnitType.MASS));
        sugar = ingredients.save(new Ingredient("Сахар", UnitType.MASS));
        baguette = products.save(new Product("Багет"));

        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        card.addItem(sugar, 20_000);
        cards.save(card);
    }

    @Test
    @DisplayName("выпечка на базе: списание, приход и остатки")
    void bakeFlow() {
        inventory.receiveIngredient(flour.getId(), 2_000_000);
        inventory.receiveIngredient(sugar.getId(), 1_000_000);

        BakeResult result = bakery.bake(baguette.getId(), 2);

        assertEquals(2, result.count());
        assertEquals(1_000_000, stockOf(flour));
        assertEquals(960_000, stockOf(sugar));
        assertEquals(2, products.findById(baguette.getId()).orElseThrow().getStock());
    }

    @Test
    @DisplayName("нехватка сырья не меняет базу")
    void insufficientStockChangesNothing() {
        inventory.receiveIngredient(flour.getId(), 2_000_000);
        inventory.receiveIngredient(sugar.getId(), 10_000);

        assertThrows(InsufficientStockException.class, () -> bakery.bake(baguette.getId(), 2));

        assertEquals(2_000_000, stockOf(flour));
        assertEquals(10_000, stockOf(sugar));
        assertEquals(0, products.findById(baguette.getId()).orElseThrow().getStock());
    }

    private long stockOf(Ingredient ingredient) {
        return ingredients.findById(ingredient.getId()).orElseThrow().getStock();
    }
}

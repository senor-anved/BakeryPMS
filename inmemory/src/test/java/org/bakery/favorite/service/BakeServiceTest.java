package org.bakery.favorite.service;

import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.exception.TechCardNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.UnitType;
import org.bakery.favorite.core.service.BakeResult;
import org.bakery.favorite.core.service.BakeService;
import org.bakery.favorite.core.service.InventoryService;
import org.bakery.favorite.inmemory.InMemoryIngredientRepository;
import org.bakery.favorite.inmemory.InMemoryProductRepository;
import org.bakery.favorite.inmemory.InMemoryTechCardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Выпечка партии: списание по техкарте, приход продукции и атомарность. */
class BakeServiceTest {

    private InMemoryIngredientRepository ingredients;
    private InMemoryProductRepository products;
    private InMemoryTechCardRepository techCards;
    private InventoryService inventory;
    private BakeService bakeService;

    private Ingredient flour;
    private Ingredient sugar;
    private Product baguette;

    @BeforeEach
    void setUp() {
        ingredients = new InMemoryIngredientRepository();
        products = new InMemoryProductRepository();
        techCards = new InMemoryTechCardRepository();
        inventory = new InventoryService(ingredients, products);
        bakeService = new BakeService(ingredients, products, techCards);

        flour = ingredients.save(new Ingredient("Мука", UnitType.MASS));
        sugar = ingredients.save(new Ingredient("Сахар", UnitType.MASS));
        baguette = products.save(new Product("Багет"));

        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);  // 500 г на багет
        card.addItem(sugar, 20_000);   // 20 г на багет
        techCards.save(card);
    }

    private long stockOf(Ingredient ingredient) {
        return ingredients.findById(ingredient.getId()).orElseThrow().getStock();
    }

    private long stockOf(Product product) {
        return products.findById(product.getId()).orElseThrow().getStock();
    }

    @Test
    @DisplayName("выпечка списывает сырьё по техкарте и добавляет продукцию")
    void bakeDeductsIngredientsAndAddsProducts() {
        inventory.receiveIngredient(flour.getId(), 5_000_000);
        inventory.receiveIngredient(sugar.getId(), 200_000);

        BakeResult result = bakeService.bake(baguette.getId(), 2);

        assertEquals(2, result.count());
        assertEquals("Багет", result.product().getName());
        assertEquals(2, result.used().size());
        assertEquals(List.of("Мука", "Сахар"),
                result.used().keySet().stream().map(Ingredient::getName).toList());

        assertEquals(4_000_000, stockOf(flour));
        assertEquals(160_000, stockOf(sugar));
        assertEquals(2, stockOf(baguette));
    }

    @Test
    @DisplayName("если не хватает одного ингредиента, не списывается ничего")
    void bakeIsAtomic() {
        inventory.receiveIngredient(flour.getId(), 5_000_000);
        inventory.receiveIngredient(sugar.getId(), 10_000); // на 2 багета нужно 40 г

        InsufficientStockException error = assertThrows(InsufficientStockException.class,
                () -> bakeService.bake(baguette.getId(), 2));

        assertEquals("Сахар", error.getIngredientName());
        assertEquals(40_000, error.getRequired());
        assertEquals(10_000, error.getAvailable());
        assertTrue(error.getMessage().contains("40 г"), error.getMessage());
        assertTrue(error.getMessage().contains("10 г"), error.getMessage());

        assertEquals(5_000_000, stockOf(flour), "мука не должна быть списана");
        assertEquals(10_000, stockOf(sugar));
        assertEquals(0, stockOf(baguette));
    }

    @Test
    @DisplayName("остатки берутся из хранилища, а не из снимков внутри техкарты")
    void bakeUsesFreshStock() {
        // Техкарта сохранена, когда на складе было по нулю — в ней лежат устаревшие снимки.
        Ingredient snapshot = techCards.findByProductId(baguette.getId())
                .orElseThrow().getItems().get(0).getIngredient();
        assertEquals(0, snapshot.getStock());

        inventory.receiveIngredient(flour.getId(), 1_000_000);
        inventory.receiveIngredient(sugar.getId(), 50_000);

        BakeResult result = bakeService.bake(baguette.getId(), 1);

        assertEquals(1, result.count());
    }

    @Test
    @DisplayName("неизвестное изделие — ошибка")
    void unknownProductRejected() {
        assertThrows(EntityNotFoundException.class, () -> bakeService.bake(999, 1));
    }

    @Test
    @DisplayName("изделие без техкарты не испечь")
    void missingTechCardRejected() {
        Product bread = products.save(new Product("Хлеб"));

        TechCardNotFoundException error = assertThrows(TechCardNotFoundException.class,
                () -> bakeService.bake(bread.getId(), 1));
        assertEquals("Хлеб", error.getProductName());
    }

    @Test
    @DisplayName("пустая техкарта не годится для выпечки")
    void emptyTechCardRejected() {
        Product croissant = products.save(new Product("Круассан"));
        techCards.save(new TechCard(croissant));

        assertThrows(IllegalStateException.class, () -> bakeService.bake(croissant.getId(), 1));
    }

    @Test
    @DisplayName("неположительное количество — ошибка")
    void nonPositiveCountRejected() {
        assertThrows(IllegalArgumentException.class, () -> bakeService.bake(baguette.getId(), 0));
        assertThrows(IllegalArgumentException.class, () -> bakeService.bake(baguette.getId(), -1));
    }
}

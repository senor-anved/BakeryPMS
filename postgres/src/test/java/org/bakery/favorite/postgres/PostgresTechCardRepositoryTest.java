package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.DuplicateTechCardException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.UnitType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PostgresTechCardRepositoryTest {

    private ConnectionFactory factory;
    private PostgresIngredientRepository ingredients;
    private PostgresProductRepository products;
    private PostgresTechCardRepository cards;

    private Ingredient flour;
    private Ingredient sugar;
    private Product baguette;

    @BeforeEach
    void setUp() {
        factory = TestDatabase.factoryOrSkip();
        TestDatabase.prepare(factory);

        ingredients = new PostgresIngredientRepository(factory);
        products = new PostgresProductRepository(factory);
        cards = new PostgresTechCardRepository(factory);

        flour = ingredients.save(new Ingredient("Мука", UnitType.MASS));
        sugar = ingredients.save(new Ingredient("Сахар", UnitType.MASS));
        baguette = products.save(new Product("Багет"));
    }

    private static long idOf(TechCard card) {
        Long id = card.getId();
        assertNotNull(id, "у сохранённой техкарты должен быть id");
        return id;
    }

    @Test
    @DisplayName("техкарта сохраняется вместе с составом и в исходном порядке")
    void savesCompositionInOrder() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        card.addItem(sugar, 20_000);

        TechCard saved = cards.save(card);

        TechCard found = cards.findByProductId(baguette.getId()).orElseThrow();
        assertEquals(idOf(saved), found.getId().longValue());
        assertEquals(2, found.getItems().size());
        assertEquals("Мука", found.getItems().get(0).getIngredient().getName());
        assertEquals(500_000, found.getItems().get(0).getQuantity());
        assertEquals("Сахар", found.getItems().get(1).getIngredient().getName());
    }

    @Test
    @DisplayName("вторая техкарта для изделия отвергается ограничением базы")
    void secondCardForSameProductRejected() {
        TechCard first = new TechCard(baguette);
        first.addItem(flour, 500_000);
        cards.save(first);

        TechCard second = new TechCard(baguette);
        second.addItem(sugar, 1000);

        DuplicateTechCardException error = assertThrows(DuplicateTechCardException.class,
                () -> cards.save(second));
        assertEquals("Багет", error.getProductName());
    }

    @Test
    @DisplayName("обновление заменяет состав целиком")
    void updateReplacesComposition() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        TechCard saved = cards.save(card);

        TechCard changed = new TechCard(saved.getId(), baguette);
        changed.addItem(flour, 450_000);
        changed.addItem(sugar, 20_000);
        cards.save(changed);

        TechCard found = cards.findById(idOf(saved)).orElseThrow();
        assertEquals(2, found.getItems().size());
        assertEquals(450_000, found.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("техкарту нельзя сохранить для несохранённого изделия")
    void unsavedProductRejected() {
        TechCard card = new TechCard(new Product("Круассан"));
        card.addItem(flour, 1000);

        assertThrows(IllegalArgumentException.class, () -> cards.save(card));
    }

    @Test
    @DisplayName("удаление техкарты удаляет и состав")
    void deletingCardRemovesComposition() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        TechCard saved = cards.save(card);

        cards.deleteById(idOf(saved));

        assertTrue(cards.findById(idOf(saved)).isEmpty());
        assertEquals(0, TestDatabase.count(factory, "tech_card_items"));
    }

    @Test
    @DisplayName("ошибка в составе откатывает всю техкарту целиком")
    void failedItemRollsBackWholeCard() {
        Ingredient ghost = new Ingredient(999L, "Несуществующее сырьё", UnitType.MASS, 0);
        TechCard card = new TechCard(baguette);
        card.addItem(ghost, 1000);

        assertThrows(DatabaseException.class, () -> cards.save(card));
        assertEquals(0, TestDatabase.count(factory, "tech_cards"),
                "после ошибки в составе техкарты быть не должно");
    }
}

package org.bakery.favorite.inmemory;

import org.bakery.favorite.core.exception.DuplicateTechCardException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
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

/** Контракт хранения техкарт, включая ограничение 1:1 с изделием. */
class InMemoryTechCardRepositoryTest {

    private InMemoryIngredientRepository ingredients;
    private InMemoryProductRepository products;
    private InMemoryTechCardRepository cards;

    private Ingredient flour;
    private Ingredient sugar;
    private Product baguette;

    @BeforeEach
    void setUp() {
        ingredients = new InMemoryIngredientRepository();
        products = new InMemoryProductRepository();
        cards = new InMemoryTechCardRepository();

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
    @DisplayName("техкарта сохраняется вместе с составом и получает id")
    void savesComposition() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        card.addItem(sugar, 30_000);

        TechCard saved = cards.save(card);
        assertEquals(1, idOf(saved));

        TechCard found = cards.findByProductId(baguette.getId()).orElseThrow();
        assertEquals(2, found.getItems().size());
        assertEquals("Мука", found.getItems().get(0).getIngredient().getName());
        assertEquals(500_000, found.getItems().get(0).getQuantity());
        assertEquals(30_000, found.getItems().get(1).getQuantity());
    }

    @Test
    @DisplayName("состав хранится снимком: изменение найденного ингредиента не меняет техкарту")
    void compositionIsSnapshot() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        TechCard saved = cards.save(card);

        TechCard found = cards.findById(idOf(saved)).orElseThrow();
        found.getItems().get(0).getIngredient().receive(9_000_000);

        TechCard stored = cards.findById(idOf(saved)).orElseThrow();
        assertEquals(0, stored.getItems().get(0).getIngredient().getStock());
    }

    @Test
    @DisplayName("изменение найденной техкарты не меняет хранилище")
    void findReturnsSnapshot() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        TechCard saved = cards.save(card);

        TechCard found = cards.findById(idOf(saved)).orElseThrow();
        found.addItem(sugar, 1000);

        assertEquals(1, cards.findById(idOf(saved)).orElseThrow().getItems().size());
    }

    @Test
    @DisplayName("вторая техкарта для того же изделия — ошибка")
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
    @DisplayName("обновление техкарты заменяет состав целиком")
    void updateReplacesComposition() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        TechCard saved = cards.save(card);
        long cardId = idOf(saved);

        TechCard changed = new TechCard(saved.getId(), baguette);
        changed.addItem(flour, 450_000);
        changed.addItem(sugar, 20_000);
        cards.save(changed);

        TechCard found = cards.findById(cardId).orElseThrow();
        assertEquals(2, found.getItems().size());
        assertEquals(450_000, found.getItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("техкарту нельзя сохранить для несохранённого изделия")
    void unsavedProductRejected() {
        Product fresh = new Product("Круассан");
        TechCard card = new TechCard(fresh);
        card.addItem(flour, 1000);

        assertThrows(IllegalArgumentException.class, () -> cards.save(card));
    }

    @Test
    @DisplayName("findByProductId у изделия без техкарты пуст")
    void findByProductIdEmpty() {
        assertTrue(cards.findByProductId(baguette.getId()).isEmpty());
    }

    @Test
    @DisplayName("findAll возвращает техкарты всех изделий; порядок не важен")
    void findAllReturnsAll() {
        Product bread = products.save(new Product("Хлеб"));

        TechCard forBaguette = new TechCard(baguette);
        forBaguette.addItem(flour, 1000);
        cards.save(forBaguette);

        TechCard forBread = new TechCard(bread);
        forBread.addItem(flour, 2000);
        cards.save(forBread);

        List<String> productNames = cards.findAll().stream()
                .map(card -> card.getProduct().getName())
                .toList();
        assertEquals(2, productNames.size());
        assertTrue(productNames.containsAll(List.of("Багет", "Хлеб")));
    }

    @Test
    @DisplayName("deleteById удаляет и не падает на отсутствующей записи")
    void deleteIsIdempotent() {
        TechCard card = new TechCard(baguette);
        card.addItem(flour, 500_000);
        TechCard saved = cards.save(card);

        cards.deleteById(idOf(saved));
        cards.deleteById(idOf(saved));

        assertTrue(cards.findById(idOf(saved)).isEmpty());
        assertTrue(cards.findAll().isEmpty());
    }

    @Test
    @DisplayName("обновление неизвестного id — ошибка")
    void updateUnknownIdRejected() {
        TechCard ghost = new TechCard(77L, baguette);
        ghost.addItem(flour, 1000);

        assertThrows(EntityNotFoundException.class, () -> cards.save(ghost));
    }
}

package org.bakery.favorite.inmemory;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.UnitType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Контракт справочника сырья. Тесты описывают поведение порта
 * {@code IngredientRepository}, а не детали HashMap.
 */
class InMemoryIngredientRepositoryTest {

    private InMemoryIngredientRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryIngredientRepository();
    }

    private static Ingredient ingredient(String name) {
        return new Ingredient(name, UnitType.MASS);
    }

    private static long idOf(Ingredient ingredient) {
        Long id = ingredient.getId();
        assertNotNull(id, "у сохранённой записи должен быть id");
        return id;
    }

    @Test
    @DisplayName("новая запись получает id, начиная с 1")
    void newIngredientGetsId() {
        Ingredient saved = repository.save(ingredient("Мука"));

        assertEquals(1, idOf(saved));
        assertEquals("Мука", saved.getName());
        assertEquals(UnitType.MASS, saved.getUnitType());
        assertEquals(0, saved.getStock());
    }

    @Test
    @DisplayName("save сохраняет снимок: изменение исходного объекта не меняет хранилище")
    void saveStoresSnapshot() {
        Ingredient original = ingredient("Мука");
        original.receive(1000);

        repository.save(original);
        original.receive(9999);

        Ingredient stored = repository.findById(1).orElseThrow();
        assertEquals(1000, stored.getStock());
    }

    @Test
    @DisplayName("findById возвращает снимок: изменение найденного не меняет хранилище")
    void findByIdReturnsSnapshot() {
        repository.save(ingredient("Мука"));

        Ingredient found = repository.findById(1).orElseThrow();
        found.receive(7000);

        assertEquals(0, repository.findById(1).orElseThrow().getStock());
    }

    @Test
    @DisplayName("повтор названия — ошибка")
    void duplicateNameRejected() {
        repository.save(ingredient("Мука"));

        DuplicateNameException error = assertThrows(DuplicateNameException.class,
                () -> repository.save(ingredient("Мука")));
        assertEquals("Сырьё", error.getEntityType());
        assertEquals("Мука", error.getName());
    }

    @Test
    @DisplayName("обновление по id меняет остаток")
    void updateChangesStock() {
        Ingredient saved = repository.save(ingredient("Мука"));

        saved.receive(2500);
        repository.save(saved);

        assertEquals(2500, repository.findById(idOf(saved)).orElseThrow().getStock());
    }

    @Test
    @DisplayName("обновление неизвестного id — ошибка, а не вставка")
    void updateUnknownIdRejected() {
        Ingredient ghost = new Ingredient(99L, "Сахар", UnitType.MASS, 0);

        assertThrows(EntityNotFoundException.class, () -> repository.save(ghost));
    }

    @Test
    @DisplayName("переименование в занятое имя — ошибка, своё имя — можно")
    void renameConflict() {
        repository.save(ingredient("Мука"));
        Ingredient sugar = repository.save(ingredient("Сахар"));

        Ingredient toTakenName = new Ingredient(idOf(sugar), "Мука", UnitType.MASS, sugar.getStock());
        assertThrows(DuplicateNameException.class, () -> repository.save(toTakenName));

        Ingredient renamed = new Ingredient(idOf(sugar), "Сахарный песок", UnitType.MASS,
                sugar.getStock());
        repository.save(renamed);

        assertTrue(repository.findByName("Сахар").isEmpty());
        assertTrue(repository.findByName("Сахарный песок").isPresent());
    }

    @Test
    @DisplayName("findByName ищет по точному названию")
    void findByName() {
        repository.save(ingredient("Мука"));

        assertTrue(repository.findByName("Мука").isPresent());
        assertTrue(repository.findByName("мука").isEmpty());
        assertTrue(repository.findByName("Соль").isEmpty());
    }

    @Test
    @DisplayName("findAll возвращает снимки: изменение элементов списка не меняет хранилище")
    void findAllReturnsSnapshots() {
        repository.save(ingredient("Мука"));

        repository.findAll().get(0).receive(5000);

        assertEquals(0, repository.findById(1).orElseThrow().getStock());
    }

    @Test
    @DisplayName("findAll возвращает все записи; порядок не важен")
    void findAllReturnsAll() {
        repository.save(ingredient("Сахар"));
        repository.save(ingredient("Мука"));
        repository.save(ingredient("Дрожжи"));

        List<String> names = repository.findAll().stream().map(Ingredient::getName).toList();
        assertEquals(3, names.size());
        assertTrue(names.containsAll(List.of("Дрожжи", "Мука", "Сахар")));
    }

    @Test
    @DisplayName("deleteById удаляет и не падает на отсутствующей записи")
    void deleteIsIdempotent() {
        Ingredient saved = repository.save(ingredient("Мука"));

        repository.deleteById(idOf(saved));
        repository.deleteById(idOf(saved));

        assertTrue(repository.findById(idOf(saved)).isEmpty());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    @DisplayName("id удалённой записи не переиспользуется")
    void deletedIdIsNotReused() {
        Ingredient first = repository.save(ingredient("Мука"));
        repository.deleteById(idOf(first));

        Ingredient second = repository.save(ingredient("Сахар"));
        assertEquals(2, idOf(second));
    }

    @Test
    @DisplayName("null не принимается")
    void nullRejected() {
        assertThrows(IllegalArgumentException.class, () -> repository.save(null));
    }

    @Test
    @DisplayName("receive и writeOff меняют остаток одной операцией")
    void stockChanges() {
        Ingredient saved = repository.save(ingredient("Мука"));

        assertEquals(1_000_000, repository.receive(idOf(saved), 1_000_000).getStock());
        assertEquals(700_000, repository.writeOff(idOf(saved), 300_000).getStock());
        assertEquals(700_000, repository.findById(idOf(saved)).orElseThrow().getStock());
    }

    @Test
    @DisplayName("списание больше остатка оставляет остаток прежним")
    void writeOffTooMuchKeepsStock() {
        Ingredient saved = repository.save(ingredient("Мука"));
        repository.receive(idOf(saved), 100_000);

        InsufficientStockException error = assertThrows(InsufficientStockException.class,
                () -> repository.writeOff(idOf(saved), 200_000));

        assertEquals("Мука", error.getIngredientName());
        assertEquals(100_000, repository.findById(idOf(saved)).orElseThrow().getStock());
    }

    @Test
    @DisplayName("операции остатка по неизвестному id — ошибка")
    void stockChangeUnknownIdRejected() {
        assertThrows(EntityNotFoundException.class, () -> repository.receive(999, 1000));
        assertThrows(EntityNotFoundException.class, () -> repository.writeOff(999, 1000));
    }
}

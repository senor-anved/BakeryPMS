package org.bakery.favorite.postgres;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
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

/** Тот же контракт порта, что и у хранилища в памяти, но на настоящей базе. */
class PostgresIngredientRepositoryTest {

    private ConnectionFactory factory;
    private PostgresIngredientRepository repository;

    @BeforeEach
    void setUp() {
        factory = TestDatabase.factoryOrSkip();
        TestDatabase.prepare(factory);
        repository = new PostgresIngredientRepository(factory);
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
    @DisplayName("новая запись получает id от последовательности")
    void newIngredientGetsId() {
        Ingredient saved = repository.save(ingredient("Мука"));

        assertEquals(1, idOf(saved));
        assertEquals("Мука", saved.getName());
        assertEquals(UnitType.MASS, saved.getUnitType());
        assertEquals(0, saved.getStock());
    }

    @Test
    @DisplayName("save сохраняет значения, а не ссылку на объект")
    void saveStoresValues() {
        Ingredient original = ingredient("Мука");
        original.receive(1000);

        repository.save(original);
        original.receive(9999);

        assertEquals(1000, repository.findById(1).orElseThrow().getStock());
    }

    @Test
    @DisplayName("findById отдаёт копию: изменение объекта не меняет базу")
    void findByIdReturnsCopy() {
        repository.save(ingredient("Мука"));

        Ingredient found = repository.findById(1).orElseThrow();
        found.receive(7000);

        assertEquals(0, repository.findById(1).orElseThrow().getStock());
    }

    @Test
    @DisplayName("повтор названия переводится в доменное исключение")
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
        assertThrows(EntityNotFoundException.class,
                () -> repository.save(new Ingredient(99L, "Сахар", UnitType.MASS, 0)));
    }

    @Test
    @DisplayName("findByName ищет по точному названию")
    void findByName() {
        repository.save(ingredient("Мука"));

        assertTrue(repository.findByName("Мука").isPresent());
        assertTrue(repository.findByName("мука").isEmpty());
    }

    @Test
    @DisplayName("findAll возвращает все записи")
    void findAll() {
        repository.save(ingredient("Сахар"));
        repository.save(ingredient("Мука"));

        List<String> names = repository.findAll().stream().map(Ingredient::getName).toList();
        assertEquals(2, names.size());
        assertTrue(names.containsAll(List.of("Мука", "Сахар")));
    }

    @Test
    @DisplayName("deleteById удаляет и не падает на отсутствующей записи")
    void deleteIsIdempotent() {
        Ingredient saved = repository.save(ingredient("Мука"));

        repository.deleteById(idOf(saved));
        repository.deleteById(idOf(saved));

        assertTrue(repository.findById(idOf(saved)).isEmpty());
    }

    @Test
    @DisplayName("id удалённой записи не переиспользуется")
    void deletedIdIsNotReused() {
        Ingredient first = repository.save(ingredient("Мука"));
        repository.deleteById(idOf(first));

        assertEquals(2, idOf(repository.save(ingredient("Сахар"))));
    }
}

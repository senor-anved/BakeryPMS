package org.bakery.favorite.inmemory;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Контракт справочника изделий. */
class InMemoryProductRepositoryTest {

    private InMemoryProductRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryProductRepository();
    }

    private static long idOf(Product product) {
        Long id = product.getId();
        assertNotNull(id, "у сохранённой записи должен быть id");
        return id;
    }

    @Test
    @DisplayName("новое изделие получает id, начиная с 1")
    void newProductGetsId() {
        Product saved = repository.save(new Product("Багет"));

        assertEquals(1, idOf(saved));
        assertEquals("Багет", saved.getName());
        assertEquals(0, saved.getStock());
    }

    @Test
    @DisplayName("save и findById работают со снимками")
    void snapshots() {
        Product original = new Product("Багет");
        original.receive(10);
        repository.save(original);
        original.receive(5);

        Product found = repository.findById(1).orElseThrow();
        assertEquals(10, found.getStock());

        found.receive(100);
        assertEquals(10, repository.findById(1).orElseThrow().getStock());
    }

    @Test
    @DisplayName("повтор названия — ошибка")
    void duplicateNameRejected() {
        repository.save(new Product("Багет"));

        assertThrows(DuplicateNameException.class, () -> repository.save(new Product("Багет")));
    }

    @Test
    @DisplayName("обновление неизвестного id — ошибка")
    void updateUnknownIdRejected() {
        assertThrows(EntityNotFoundException.class,
                () -> repository.save(new Product(42L, "Багет", 0)));
    }

    @Test
    @DisplayName("findAll возвращает все изделия; порядок не важен")
    void findAllReturnsAll() {
        repository.save(new Product("Хлеб"));
        repository.save(new Product("Батон"));
        repository.save(new Product("Круассан"));

        List<String> names = repository.findAll().stream().map(Product::getName).toList();
        assertEquals(3, names.size());
        assertTrue(names.containsAll(List.of("Батон", "Круассан", "Хлеб")));
    }

    @Test
    @DisplayName("deleteById удаляет и не падает на отсутствующей записи")
    void deleteIsIdempotent() {
        Product saved = repository.save(new Product("Багет"));

        repository.deleteById(idOf(saved));
        repository.deleteById(idOf(saved));

        assertTrue(repository.findById(idOf(saved)).isEmpty());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    @DisplayName("приём и списание изделий")
    void stockChanges() {
        Product saved = repository.save(new Product("Багет"));

        assertEquals(5, repository.receive(idOf(saved), 5).getStock());
        assertEquals(3, repository.writeOff(idOf(saved), 2).getStock());
        assertThrows(InsufficientStockException.class, () -> repository.writeOff(idOf(saved), 10));
        assertEquals(3, repository.findById(idOf(saved)).orElseThrow().getStock());
    }
}

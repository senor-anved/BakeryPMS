package org.bakery.favorite.postgres;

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

class PostgresProductRepositoryTest {

    private PostgresProductRepository repository;

    @BeforeEach
    void setUp() {
        ConnectionFactory factory = TestDatabase.factoryOrSkip();
        TestDatabase.prepare(factory);
        repository = new PostgresProductRepository(factory);
    }

    @Test
    @DisplayName("новое изделие получает id")
    void newProductGetsId() {
        Product saved = repository.save(new Product("Багет"));

        assertNotNull(saved.getId());
        assertEquals(1, saved.getId().longValue());
        assertEquals("Багет", saved.getName());
    }

    @Test
    @DisplayName("повтор названия переводится в доменное исключение")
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
    @DisplayName("findAll возвращает все изделия")
    void findAll() {
        repository.save(new Product("Хлеб"));
        repository.save(new Product("Батон"));

        List<String> names = repository.findAll().stream().map(Product::getName).toList();
        assertEquals(2, names.size());
        assertTrue(names.containsAll(List.of("Батон", "Хлеб")));
    }

    @Test
    @DisplayName("приём и списание изделий, при нехватке остаток не меняется")
    void stockChanges() {
        Product saved = repository.save(new Product("Багет"));

        assertEquals(5, repository.receive(saved.getId(), 5).getStock());
        assertEquals(3, repository.writeOff(saved.getId(), 2).getStock());
        assertThrows(InsufficientStockException.class,
                () -> repository.writeOff(saved.getId(), 10));
        assertEquals(3, repository.findById(saved.getId()).orElseThrow().getStock());
    }
}

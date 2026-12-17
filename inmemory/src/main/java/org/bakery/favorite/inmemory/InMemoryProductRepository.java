package org.bakery.favorite.inmemory;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.repository.ProductRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.bakery.favorite.inmemory.Snapshots.copy;

/**
 * Справочник изделий в памяти процесса: {@code HashMap}, ключ — id.
 *
 * <p>Хранит и возвращает только снимки ({@link Snapshots}): изменение объекта,
 * переданного в {@link #save} или полученного из методов поиска, не меняет
 * содержимое хранилища. Порядок записей в {@link #findAll()} не гарантируется.
 */
public class InMemoryProductRepository implements ProductRepository {

    /** Хранилище: ключ — id, значение — снимок изделия. */
    private final Map<Long, Product> storage = new HashMap<>();

    /** Следующий свободный id. Начинается с 1. */
    private long nextId = 1L;

    @Override
    public Product save(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Изделие не может быть пустым!");
        }
        Long productId = product.getId();
        String productName = product.getName();

        if (productId == null) {
            if (nameTaken(productName, null)) {
                throw new DuplicateNameException("Изделие", productName);
            }
            // id присваивается новой версии объекта: у Product поле id объявлено final.
            Product newProduct = new Product(nextId, productName, product.getStock());
            storage.put(newProduct.getId(), newProduct);
            nextId++;
            return copy(newProduct);
        }

        if (!storage.containsKey(productId)) {
            throw new EntityNotFoundException("Изделие", productId);
        }
        if (nameTaken(productName, productId)) {
            throw new DuplicateNameException("Изделие", productName);
        }
        storage.put(productId, copy(product));
        return copy(product);
    }

    @Override
    public Optional<Product> findById(long id) {
        return Optional.ofNullable(storage.get(id)).map(Snapshots::copy);
    }

    @Override
    public Optional<Product> findByName(String name) {
        for (Product item : storage.values()) {
            if (name.equals(item.getName())) {
                return Optional.of(copy(item));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Product> findAll() {
        return storage.values().stream().map(Snapshots::copy).toList();
    }

    @Override
    public void deleteById(long id) {
        storage.remove(id);
    }

    @Override
    public Product receive(long id, long count) {
        Product stored = requireStored(id);
        stored.receive(count);
        return copy(stored);
    }

    @Override
    public Product writeOff(long id, long count) {
        Product stored = requireStored(id);
        stored.writeOff(count);
        return copy(stored);
    }

    private Product requireStored(long id) {
        Product stored = storage.get(id);
        if (stored == null) {
            throw new EntityNotFoundException("Изделие", id);
        }
        return stored;
    }

    /**
     * Занято ли название другой записью.
     *
     * @param exceptId id записи, которую проверка не учитывает: при обновлении — её
     *                 собственный id, при создании — {@code null} (учитываются все записи)
     */
    private boolean nameTaken(String name, Long exceptId) {
        for (Product item : storage.values()) {
            if (item.getName().equals(name) && !item.getId().equals(exceptId)) {
                return true;
            }
        }
        return false;
    }
}

package org.bakery.favorite.inmemory;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.repository.IngredientRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.bakery.favorite.inmemory.Snapshots.copy;

/**
 * Справочник сырья в памяти процесса: {@code HashMap}, ключ — id.
 *
 * <p>Хранит и возвращает только снимки ({@link Snapshots}): изменение объекта,
 * переданного в {@link #save} или полученного из методов поиска, не меняет
 * содержимое хранилища. Порядок записей в {@link #findAll()} не гарантируется.
 */
public class InMemoryIngredientRepository implements IngredientRepository {

    /** Хранилище: ключ — id, значение — снимок ингредиента. */
    private final Map<Long, Ingredient> storage = new HashMap<>();

    /** Следующий свободный id. Начинается с 1: id 0 и отрицательные запрещены моделью. */
    private long nextId = 1L;

    @Override
    public Ingredient save(Ingredient ingredient) {
        if (ingredient == null) {
            throw new IllegalArgumentException("Ингредиент не может быть пустым!");
        }
        Long ingredientId = ingredient.getId();
        String ingredientName = ingredient.getName();

        if (ingredientId == null) {
            if (nameTaken(ingredientName, null)) {
                throw new DuplicateNameException("Сырьё", ingredientName);
            }
            Ingredient newIngredient = new Ingredient(nextId, ingredient.getName(),
                    ingredient.getUnitType(), ingredient.getStock());
            storage.put(newIngredient.getId(), newIngredient);
            nextId++;
            return copy(newIngredient);
        }

        if (!storage.containsKey(ingredientId)) {
            throw new EntityNotFoundException("Сырьё", ingredientId);
        }
        if (nameTaken(ingredientName, ingredientId)) {
            throw new DuplicateNameException("Сырьё", ingredientName);
        }
        storage.put(ingredientId, copy(ingredient));
        return copy(ingredient);
    }

    @Override
    public Optional<Ingredient> findById(long id) {
        return Optional.ofNullable(storage.get(id)).map(Snapshots::copy);
    }

    @Override
    public Optional<Ingredient> findByName(String name) {
        for (Ingredient item : storage.values()) {
            if (name.equals(item.getName())) {
                return Optional.of(copy(item));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Ingredient> findAll() {
        return storage.values().stream().map(Snapshots::copy).toList();
    }

    @Override
    public void deleteById(long id) {
        storage.remove(id);
    }

    @Override
    public Ingredient receive(long id, long amount) {
        Ingredient stored = requireStored(id);
        stored.receive(amount);
        return copy(stored);
    }

    @Override
    public Ingredient writeOff(long id, long amount) {
        Ingredient stored = requireStored(id);
        stored.writeOff(amount);
        return copy(stored);
    }

    private Ingredient requireStored(long id) {
        Ingredient stored = storage.get(id);
        if (stored == null) {
            throw new EntityNotFoundException("Сырьё", id);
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
        for (Ingredient item : storage.values()) {
            if (item.getName().equals(name) && !item.getId().equals(exceptId)) {
                return true;
            }
        }
        return false;
    }
}

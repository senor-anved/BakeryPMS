package org.bakery.favorite.inmemory;

import org.bakery.favorite.core.exception.DuplicateTechCardException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.TechCardItem;
import org.bakery.favorite.core.repository.TechCardRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.bakery.favorite.inmemory.Snapshots.copy;

/**
 * Техкарты в памяти процесса: {@code HashMap}, ключ — id.
 *
 * <p>Действует ограничение 1:1 — у изделия не больше одной техкарты. Хранит и
 * возвращает только снимки ({@link Snapshots}), включая состав и ссылки на изделие
 * и сырьё. Порядок записей в {@link #findAll()} не гарантируется.
 */
public class InMemoryTechCardRepository implements TechCardRepository {

    /** Хранилище: ключ — id, значение — снимок техкарты. */
    private final Map<Long, TechCard> storage = new HashMap<>();

    /** Следующий свободный id. Начинается с 1. */
    private long nextId = 1L;

    @Override
    public TechCard save(TechCard techCard) {
        if (techCard == null) {
            throw new IllegalArgumentException("Техкарта не может быть пустой!");
        }
        Product product = techCard.getProduct();
        if (product == null || product.getId() == null) {
            throw new IllegalArgumentException("Изделие техкарты ещё не сохранено");
        }
        Long productId = product.getId();
        Long cardId = techCard.getId();

        if (cardId == null) {
            if (cardTaken(productId, null)) {
                throw new DuplicateTechCardException(product.getName());
            }
            TechCard newCard = snapshotWithId(nextId, techCard);
            storage.put(newCard.getId(), newCard);
            nextId++;
            return copy(newCard);
        }

        if (!storage.containsKey(cardId)) {
            throw new EntityNotFoundException("Техкарта", cardId);
        }
        if (cardTaken(productId, cardId)) {
            throw new DuplicateTechCardException(product.getName());
        }
        TechCard updated = snapshotWithId(cardId, techCard);
        storage.put(cardId, updated);
        return copy(updated);
    }

    @Override
    public Optional<TechCard> findById(long id) {
        return Optional.ofNullable(storage.get(id)).map(Snapshots::copy);
    }

    @Override
    public Optional<TechCard> findByProductId(long productId) {
        for (TechCard item : storage.values()) {
            if (item.getProduct().getId().equals(productId)) {
                return Optional.of(copy(item));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<TechCard> findAll() {
        return storage.values().stream().map(Snapshots::copy).toList();
    }

    @Override
    public void deleteById(long id) {
        storage.remove(id);
    }

    /** Собрать независимый снимок техкарты с заданным id, скопировав изделие и состав. */
    private static TechCard snapshotWithId(Long id, TechCard source) {
        TechCard card = new TechCard(id, copy(source.getProduct()));
        for (TechCardItem item : source.getItems()) {
            card.addItem(copy(item.getIngredient()), item.getQuantity());
        }
        return card;
    }

    /**
     * Занято ли изделие другой техкартой.
     *
     * @param exceptId id техкарты, которую проверка не учитывает: при обновлении — её
     *                 собственный id, при создании — {@code null} (учитываются все записи)
     */
    private boolean cardTaken(Long productId, Long exceptId) {
        for (TechCard item : storage.values()) {
            if (productId.equals(item.getProduct().getId()) && !item.getId().equals(exceptId)) {
                return true;
            }
        }
        return false;
    }
}

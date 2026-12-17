package org.bakery.favorite.core.repository;

import org.bakery.favorite.core.exception.DuplicateTechCardException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.model.TechCard;

import java.util.List;
import java.util.Optional;

/**
 * Порт хранения техкарт.
 *
 * <p>Контракт порта:
 * <ul>
 *   <li>у изделия не больше одной техкарты (связь 1:1);</li>
 *   <li>поиск возвращает снимки объектов: изменение найденной техкарты не меняет
 *       сохранённые данные, изменения вступают в силу только через {@link #save};</li>
 *   <li>порядок записей в {@link #findAll()} не гарантируется; сортировать — забота вызывающего кода.</li>
 * </ul>
 */
public interface TechCardRepository {

    /**
     * Создать новую техкарту (id == null) или обновить существующую (id задан),
     * включая состав.
     *
     * @return снимок сохранённой техкарты с назначенным id
     * @throws DuplicateTechCardException если у изделия уже есть другая техкарта
     * @throws IllegalArgumentException    если изделие или сырьё техкарты ещё не сохранены
     * @throws EntityNotFoundException     если обновляется техкарта с неизвестным id
     */
    TechCard save(TechCard techCard);

    /** Найти техкарту по id. */
    Optional<TechCard> findById(long id);

    /** Найти техкарту изделия. */
    Optional<TechCard> findByProductId(long productId);

    /** Все техкарты; порядок не гарантируется. */
    List<TechCard> findAll();

    /** Удалить техкарту по id. Если записи нет, ничего не происходит. */
    void deleteById(long id);
}

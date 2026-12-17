package org.bakery.favorite.core.repository;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Product;

import java.util.List;
import java.util.Optional;

/**
 * Порт хранения справочника изделий.
 *
 * <p>Контракт порта:
 * <ul>
 *   <li>названия изделий уникальны;</li>
 *   <li>поиск возвращает снимки объектов: изменение найденного объекта не меняет
 *       сохранённые данные, изменения вступают в силу только через {@link #save};</li>
 *   <li>порядок записей в {@link #findAll()} не гарантируется; сортировать — забота вызывающего кода.</li>
 * </ul>
 */
public interface ProductRepository {

    /**
     * Создать новую запись (id == null) или обновить существующую (id задан).
     *
     * @return снимок сохранённой записи с назначенным id
     * @throws DuplicateNameException  если запись с таким названием уже есть
     * @throws EntityNotFoundException если обновляется запись с неизвестным id
     */
    Product save(Product product);

    /** Найти изделие по id. */
    Optional<Product> findById(long id);

    /** Найти изделие по точному названию. */
    Optional<Product> findByName(String name);

    /** Все изделия; порядок не гарантируется. */
    List<Product> findAll();

    /** Удалить изделие по id. Если записи нет, ничего не происходит. */
    void deleteById(long id);

    /**
     * Принять изделия на склад: остаток увеличивается одной операцией хранения.
     *
     * @return снимок записи после изменения
     * @throws EntityNotFoundException  если записи нет
     * @throws IllegalArgumentException если количество не положительное
     */
    Product receive(long id, long count);

    /**
     * Списать изделия: проверка остатка и уменьшение — одна операция хранения.
     *
     * @return снимок записи после изменения
     * @throws EntityNotFoundException  если записи нет
     * @throws IllegalArgumentException если количество не положительное
     * @throws InsufficientStockException если остатка не хватает; остаток не меняется
     */
    Product writeOff(long id, long count);
}

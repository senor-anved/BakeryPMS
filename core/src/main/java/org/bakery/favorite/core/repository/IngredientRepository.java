package org.bakery.favorite.core.repository;

import org.bakery.favorite.core.exception.DuplicateNameException;
import org.bakery.favorite.core.exception.EntityNotFoundException;
import org.bakery.favorite.core.exception.InsufficientStockException;
import org.bakery.favorite.core.model.Ingredient;

import java.util.List;
import java.util.Optional;

/**
 * Порт хранения справочника сырья.
 *
 * <p>Контракт порта:
 * <ul>
 *   <li>названия ингредиентов уникальны;</li>
 *   <li>поиск возвращает снимки объектов: изменение найденного объекта не меняет
 *       сохранённые данные, изменения вступают в силу только через {@link #save};</li>
 *   <li>порядок записей в {@link #findAll()} не гарантируется; сортировать — забота вызывающего кода.</li>
 * </ul>
 */
public interface IngredientRepository {

    /**
     * Создать новую запись (id == null) или обновить существующую (id задан).
     *
     * @return снимок сохранённой записи с назначенным id
     * @throws DuplicateNameException  если запись с таким названием уже есть
     * @throws EntityNotFoundException если обновляется запись с неизвестным id
     */
    Ingredient save(Ingredient ingredient);

    /** Найти ингредиент по id. */
    Optional<Ingredient> findById(long id);

    /** Найти ингредиент по точному названию. */
    Optional<Ingredient> findByName(String name);

    /** Все ингредиенты; порядок не гарантируется. */
    List<Ingredient> findAll();

    /** Удалить ингредиент по id. Если записи нет, ничего не происходит. */
    void deleteById(long id);

    /**
     * Принять сырьё: остаток увеличивается одной операцией хранения.
     *
     * <p>Отдельный метод, а не «прочитать, изменить, сохранить»: при двух
     * одновременных поступлениях второй {@code save} затер бы первое.
     *
     * @return снимок записи после изменения
     * @throws EntityNotFoundException  если записи нет
     * @throws IllegalArgumentException если количество не положительное
     */
    Ingredient receive(long id, long amount);

    /**
     * Списать сырьё: проверка остатка и уменьшение выполняются одной операцией
     * хранения, поэтому два одновременных списания не уведут остаток в минус.
     *
     * @return снимок записи после изменения
     * @throws EntityNotFoundException  если записи нет
     * @throws IllegalArgumentException если количество не положительное
     * @throws InsufficientStockException если остатка не хватает; остаток не меняется
     */
    Ingredient writeOff(long id, long amount);
}

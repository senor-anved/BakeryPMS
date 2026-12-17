package org.bakery.favorite.core.model;

import org.bakery.favorite.core.exception.InsufficientStockException;

/**
 * Изделие (запись справочника) и его остаток на складе готовой продукции.
 * Остаток считается в штуках.
 */
public class Product extends StockItem {

    /** Новое изделие, ещё не сохранённое в хранилище: id нет, остаток нулевой. */
    public Product(String name) {
        super(name);
    }

    /** Изделие, восстановленное из хранилища: id уже назначен. */
    public Product(Long id, String name, long stock) {
        super(id, name, stock);
    }

    @Override
    protected InsufficientStockException insufficientStock(long required, long available) {
        return new InsufficientStockException(getName(), required, available, UnitType.PIECE);
    }
}
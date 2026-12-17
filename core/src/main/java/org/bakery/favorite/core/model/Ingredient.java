package org.bakery.favorite.core.model;

import org.bakery.favorite.core.exception.InsufficientStockException;

/**
 * Ингредиент (запись справочника) и его остаток на складе сырья.
 * Остаток хранится целым числом в базовой единице вида величины:
 * миллиграммах, миллилитрах или штуках.
 */
public class Ingredient extends StockItem {

    private final UnitType unitType;

    /**
     * Новый ингредиент, ещё не сохранённый в хранилище: id нет, остаток нулевой.
     */
    public Ingredient(String name, UnitType unitType) {
        this(null, name, unitType, 0);
    }

    /**
     * Ингредиент, восстановленный из хранилища: id уже назначен.
     */
    public Ingredient(Long id, String name, UnitType unitType, long stock) {
        if (unitType == null) {
            throw new IllegalArgumentException("Единица измерения не указана");
        }

        super(id, name, stock);
        this.unitType = unitType;
    }

    @Override
    protected String formatStock() {
        return getStock() + " " + unitType.getBaseUnit();
    }

    @Override
    protected InsufficientStockException insufficientStock(long required, long available) {
        return new InsufficientStockException(getName(), required, available, unitType);
    }

    public UnitType getUnitType() {
        return unitType;
    }
}
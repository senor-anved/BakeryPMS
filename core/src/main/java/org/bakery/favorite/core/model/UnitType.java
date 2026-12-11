package org.bakery.favorite.core.model;

/**
 * Вид величины, в которой учитывается сырьё.
 * Количество всегда хранится целым числом в базовой единице своего вида.
 */
public enum UnitType {

    MASS("мг"),
    VOLUME("мл"),
    PIECE("шт");

    private final String baseUnit;

    UnitType(String baseUnit) {
        this.baseUnit = baseUnit;
    }

    public String getBaseUnit() {
        return baseUnit;
    }
}
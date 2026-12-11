package org.bakery.favorite.core;

import org.bakery.favorite.core.model.UnitType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuantityTest {

    @Test
    @DisplayName("килограммы и граммы переводятся в миллиграммы")
    void parsesMass() {
        assertEquals(2_000_000, Quantity.parse(UnitType.MASS, "2 кг"));
        assertEquals(1_500_000, Quantity.parse(UnitType.MASS, "1,5 кг"));
        assertEquals(1_500_000, Quantity.parse(UnitType.MASS, "1.5кг"));
        assertEquals(500_000, Quantity.parse(UnitType.MASS, "500 г"));
        assertEquals(500, Quantity.parse(UnitType.MASS, "500 мг"));
    }

    @Test
    @DisplayName("объём и штуки разбираются в своих единицах")
    void parsesVolumeAndPieces() {
        assertEquals(2_000, Quantity.parse(UnitType.VOLUME, "2 л"));
        assertEquals(300, Quantity.parse(UnitType.VOLUME, "300 мл"));
        assertEquals(12, Quantity.parse(UnitType.PIECE, "12 шт"));
    }

    @Test
    @DisplayName("чужая единица отвергается")
    void rejectsWrongUnit() {
        assertThrows(IllegalArgumentException.class,
                () -> Quantity.parse(UnitType.MASS, "2 л"));
        assertThrows(IllegalArgumentException.class,
                () -> Quantity.parse(UnitType.PIECE, "300 г"));
    }

    @Test
    @DisplayName("ноль и мусор отвергаются")
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class,
                () -> Quantity.parse(UnitType.MASS, "0 кг"));
        assertThrows(IllegalArgumentException.class,
                () -> Quantity.parse(UnitType.MASS, "много"));
        assertThrows(IllegalArgumentException.class,
                () -> Quantity.parse(UnitType.MASS, "2"));
        assertThrows(IllegalArgumentException.class,
                () -> Quantity.parse(UnitType.MASS, null));
    }

    @Test
    @DisplayName("печать массы: кг, г, мг")
    void formatsMass() {
        assertEquals("1 кг 500 г", Quantity.format(UnitType.MASS, 1_500_000));
        assertEquals("2 кг", Quantity.format(UnitType.MASS, 2_000_000));
        assertEquals("500 г", Quantity.format(UnitType.MASS, 500_000));
        assertEquals("250 мг", Quantity.format(UnitType.MASS, 250));
        assertEquals("0 мг", Quantity.format(UnitType.MASS, 0));
    }

    @Test
    @DisplayName("печать объёма и штук")
    void formatsVolumeAndPieces() {
        assertEquals("1 л 500 мл", Quantity.format(UnitType.VOLUME, 1_500));
        assertEquals("300 мл", Quantity.format(UnitType.VOLUME, 300));
        assertEquals("12 шт", Quantity.format(UnitType.PIECE, 12));
    }

    @Test
    @DisplayName("разбор и печать согласованы")
    void roundTrip() {
        long base = Quantity.parse(UnitType.MASS, "1,5 кг");
        assertEquals("1 кг 500 г", Quantity.format(UnitType.MASS, base));
    }
}

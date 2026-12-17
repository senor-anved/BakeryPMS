package org.bakery.favorite.core;

import org.bakery.favorite.core.model.UnitType;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Перевод количеств между человеческими и базовыми единицами.
 *
 * <p>В модели остатки хранятся целыми числами в базовой единице: миллиграммах,
 * миллилитрах или штуках. Пользователь же вводит «2 кг», «500 г», «300 мл», «12 шт».
 * Этот класс переводит одно в другое.
 *
 * <p>{@link #parse} принимает число и единицу (пробел не обязателен, дробная часть —
 * через запятую или точку) и возвращает количество в базовых единицах.
 * {@link #format} делает обратное — печатает «1 кг 500 г» вместо «1500000 мг».
 */
public final class Quantity {

    private static final Pattern NUMBER_AND_UNIT =
            Pattern.compile("^\\s*(\\d+(?:[.,]\\d+)?)\\s*([a-zA-Zа-яА-ЯёЁ]+)\\s*$");

    private Quantity() {
        throw new AssertionError("утилитарный класс");
    }

    /**
     * Разобрать количество вида «2 кг», «1,5 кг», «500г», «300 мл», «12 шт».
     *
     * @return количество в базовых единицах (мг, мл, шт)
     * @throws IllegalArgumentException если строка не разобрана, единица не подходит
     *                                  к виду величины или количество не положительное
     */
    public static long parse(UnitType type, String text) {
        if (type == null) {
            throw new IllegalArgumentException("Вид величины не указан");
        }
        if (text == null) {
            throw new IllegalArgumentException("Количество не указано");
        }
        Matcher matcher = NUMBER_AND_UNIT.matcher(text);
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "Не понял количество «" + text + "». Пример: 2 кг или 500 г");
        }
        double value = Double.parseDouble(matcher.group(1).replace(',', '.'));
        long factor = factorOf(type, matcher.group(2).toLowerCase());

        long amount = Math.round(value * factor);
        if (amount <= 0) {
            throw new IllegalArgumentException("Количество должно быть положительным: " + text);
        }
        return amount;
    }

    /** Напечатать количество в базовых единицах подходящими единицами: «1 кг 500 г». */
    public static String format(UnitType type, long baseAmount) {
        if (type == null) {
            throw new IllegalArgumentException("Вид величины не указан");
        }
        if (baseAmount < 0) {
            throw new IllegalArgumentException("Количество не может быть отрицательным: " + baseAmount);
        }
        return switch (type) {
            case MASS -> formatScaled(baseAmount, 1_000_000, "кг", 1_000, "г", "мг");
            case VOLUME -> formatScaled(baseAmount, 1_000, "л", 1, "мл", "мл");
            case PIECE -> baseAmount + " шт";
        };
    }

    private static long factorOf(UnitType type, String unit) {
        return switch (type) {
            case MASS -> switch (unit) {
                case "мг" -> 1L;
                case "г" -> 1_000L;
                case "кг" -> 1_000_000L;
                default -> throw unsupportedUnit(type, unit);
            };
            case VOLUME -> switch (unit) {
                case "мл" -> 1L;
                case "л" -> 1_000L;
                default -> throw unsupportedUnit(type, unit);
            };
            case PIECE -> switch (unit) {
                case "шт" -> 1L;
                default -> throw unsupportedUnit(type, unit);
            };
        };
    }

    private static IllegalArgumentException unsupportedUnit(UnitType type, String unit) {
        String allowed = switch (type) {
            case MASS -> "мг, г, кг";
            case VOLUME -> "мл, л";
            case PIECE -> "шт";
        };
        return new IllegalArgumentException(
                "Единица «" + unit + "» не подходит для этой величины. Допустимы: " + allowed);
    }

    /**
     * Напечатать количество, у которого есть крупная единица (кг для массы, л для объёма)
     * и мелкая (г, мл).
     */
    private static String formatScaled(long amount, long largeFactor, String largeName,
                                       long smallFactor, String smallName, String tinyName) {
        if (amount >= largeFactor) {
            long large = amount / largeFactor;
            long small = (amount % largeFactor) / smallFactor;
            return small == 0
                    ? large + " " + largeName
                    : large + " " + largeName + " " + small + " " + smallName;
        }
        if (amount >= smallFactor) {
            long value = amount / smallFactor;
            return value + " " + smallName;
        }
        return amount + " " + tinyName;
    }
}

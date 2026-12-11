package org.bakery.favorite.core.exception;

import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.model.UnitType;

/**
 * Выбрасывается, когда на складе не хватает сырья для списания.
 *
 * <p>Если вид величины известен, числа в сообщении печатаются в человеческих
 * единицах («нужно 40 г, на складе 0 г»), иначе — в базовых.
 */
public class InsufficientStockException extends RuntimeException {

    private final String ingredientName;
    private final long required;
    private final long available;

    public InsufficientStockException(String ingredientName, long required, long available) {
        this(ingredientName, required, available, null);
    }

    public InsufficientStockException(String ingredientName, long required, long available,
                                      UnitType unitType) {
        super(buildMessage(ingredientName, required, available, unitType));
        this.ingredientName = ingredientName;
        this.required = required;
        this.available = available;
    }

    private static String buildMessage(String ingredientName, long required, long available,
                                       UnitType unitType) {
        if (unitType == null) {
            return "Не хватает «" + ingredientName + "»: нужно " + required
                    + ", на складе " + available;
        }
        return "Не хватает «" + ingredientName + "»: нужно " + Quantity.format(unitType, required)
                + ", на складе " + Quantity.format(unitType, available);
    }

    public String getIngredientName() {
        return ingredientName;
    }

    public long getRequired() {
        return required;
    }

    public long getAvailable() {
        return available;
    }
}

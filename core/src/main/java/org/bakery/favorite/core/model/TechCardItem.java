package org.bakery.favorite.core.model;

import java.util.Objects;


public class TechCardItem {

    private final Ingredient ingredient;
    private final long quantity;

    public TechCardItem(Ingredient ingredient, long quantity) {
        if (ingredient == null) {
            throw new IllegalArgumentException("Ссылка на ингредиент не может быть пустой");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Кол-во не может быть отрицательным: " + quantity);
        }

        this.ingredient = ingredient;
        this.quantity = quantity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TechCardItem that)) return false;
        return quantity == that.quantity && ingredient.equals(that.ingredient);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ingredient, quantity);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{ingredient='" + ingredient.getName()
                + "', quantity=" + quantity + " " + ingredient.getUnitType().getBaseUnit() + "}";
    }

    public long getQuantity() {
        return quantity;
    }

    public Ingredient getIngredient() {
        return ingredient;
    }
}

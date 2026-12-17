package org.bakery.favorite.inmemory;

import org.bakery.favorite.core.model.Ingredient;
import org.bakery.favorite.core.model.Product;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.TechCardItem;


final class Snapshots {

    private Snapshots() {
        // утилитарный класс
        throw new UnsupportedOperationException("Snapshots - Utility class");
    }

    static Ingredient copy(Ingredient source) {
        return source == null ? null : new Ingredient(source.getId(), source.getName(),
                source.getUnitType(), source.getStock());
    }

    static Product copy(Product source) {
        return source == null ? null :
                new Product(source.getId(), source.getName(), source.getStock());
    }

    static TechCard copy(TechCard source) {
        TechCard techCardCopy = new TechCard(source.getId(), copy(source.getProduct()));
        for (TechCardItem item : source.getItems()) {
            techCardCopy.addItem(copy(item.getIngredient()), item.getQuantity());
        }
        return techCardCopy;
    }
}

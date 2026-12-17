package org.bakery.favorite.web;

import org.bakery.favorite.core.Quantity;
import org.bakery.favorite.core.model.TechCard;
import org.bakery.favorite.core.model.TechCardItem;
import org.bakery.favorite.core.repository.TechCardRepository;

import java.util.Comparator;
import java.util.List;

/** Техкарта для JSP: изделие и состав с отформатированными количествами. */
public record TechCardView(Long id, String productName, List<TechCardRow> rows) {

    static List<TechCardView> load(TechCardRepository repository) {
        return repository.findAll().stream()
                .sorted(Comparator.comparingLong(TechCard::getId))
                .map(TechCardView::from)
                .toList();
    }

    static TechCardView from(TechCard card) {
        List<TechCardRow> rows = card.getItems().stream()
                .map(item -> new TechCardRow(
                        item.getIngredient().getName(),
                        Quantity.format(item.getIngredient().getUnitType(), item.getQuantity())))
                .toList();
        return new TechCardView(card.getId(), card.getProduct().getName(), rows);
    }
}

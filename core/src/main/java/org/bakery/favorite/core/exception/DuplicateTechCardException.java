package org.bakery.favorite.core.exception;

/**
 * Выбрасывается, когда у изделия уже есть техкарта: связь изделие — техкарта 1:1.
 * На 2-м этапе этому исключению соответствует UNIQUE-ограничение на tech_cards.product_id.
 */
public class DuplicateTechCardException extends RuntimeException {

    private final String productName;

    public DuplicateTechCardException(String productName) {
        super("У изделия «" + productName + "» уже есть техкарта");
        this.productName = productName;
    }

    public String getProductName() {
        return productName;
    }
}

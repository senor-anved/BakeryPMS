package org.bakery.favorite.core.exception;

/** Выбрасывается, когда у изделия нет техкарты, а без неё выпечка невозможна. */
public class TechCardNotFoundException extends RuntimeException {

    private final String productName;

    public TechCardNotFoundException(String productName) {
        super("У изделия «" + productName + "» нет техкарты");
        this.productName = productName;
    }

    public String getProductName() {
        return productName;
    }
}

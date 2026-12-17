package org.bakery.favorite.core.exception;

/**
 * Выбрасывается, когда в справочнике уже есть запись с таким названием.
 * На 2-м этапе этому исключению соответствует нарушение UNIQUE-ограничения.
 */
public class DuplicateNameException extends RuntimeException {

    private final String entityType;
    private final String name;

    public DuplicateNameException(String entityType, String name) {
        super(entityType + " с названием «" + name + "» уже есть в справочнике");
        this.entityType = entityType;
        this.name = name;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getName() {
        return name;
    }
}

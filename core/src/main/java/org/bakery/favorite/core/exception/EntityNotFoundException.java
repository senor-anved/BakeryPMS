package org.bakery.favorite.core.exception;

/** Выбрасывается, когда запись с указанным id отсутствует. */
public class EntityNotFoundException extends RuntimeException {

    private final String entityType;
    private final long id;

    public EntityNotFoundException(String entityType, long id) {
        super(entityType + " с id=" + id + " не найден");
        this.entityType = entityType;
        this.id = id;
    }

    public String getEntityType() {
        return entityType;
    }

    public long getId() {
        return id;
    }
}

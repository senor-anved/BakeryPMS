package org.bakery.favorite.postgres;

/**
 * Ошибка работы с базой, у которой нет доменного смысла: нет соединения,
 * синтаксис SQL, нарушение внешнего ключа и т. п.
 *
 * <p>Нарушения, которые являются частью контракта портов (повтор названия,
 * вторая техкарта у изделия), транслируются в доменные исключения core —
 * вызывающий код не должен знать про SQLState.
 */
public class DatabaseException extends RuntimeException {

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}

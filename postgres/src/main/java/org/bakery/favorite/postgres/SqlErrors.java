package org.bakery.favorite.postgres;

import java.sql.SQLException;

/** Распознавание состояний SQL, важных для контракта портов. */
final class SqlErrors {

    /** Нарушение уникальности (UNIQUE или PRIMARY KEY). */
    private static final String UNIQUE_VIOLATION = "23505";

    /** Нарушение внешнего ключа. */
    private static final String FOREIGN_KEY_VIOLATION = "23503";

    private SqlErrors() {
        throw new AssertionError("утилитарный класс");
    }

    static boolean isUniqueViolation(SQLException e) {
        return UNIQUE_VIOLATION.equals(e.getSQLState());
    }

    static boolean isForeignKeyViolation(SQLException e) {
        return FOREIGN_KEY_VIOLATION.equals(e.getSQLState());
    }
}

package org.bakery.favorite.web;

/** Разбор параметров форм: одинаковые проверки в одном месте. */
final class FormValues {

    private FormValues() {
    }

    /** Numeric id из формы. */
    static long id(String raw, String subject) {
        try {
            return Long.parseLong(raw == null ? "" : raw.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Не указано: " + subject);
        }
    }

    /** Положительное целое из формы. */
    static long positive(String raw, String subject) {
        long value;
        try {
            value = Long.parseLong(raw == null ? "" : raw.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(subject + " должно быть целым числом");
        }
        if (value <= 0) {
            throw new IllegalArgumentException(subject + " должно быть положительным: " + value);
        }
        return value;
    }
}

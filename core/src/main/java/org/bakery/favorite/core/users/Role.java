package org.bakery.favorite.core.users;

/**
 * Роль пользователя системы: определяет доступные ему операции.
 *
 * <p>В базе хранится имя константы ({@code BAKER}), а в интерфейсе показывается
 * {@link #getTitle()} — по-русски.
 */
public enum Role {

    BAKER("Пекарь", "выпечка партии"),
    STOREKEEPER("Кладовщик", "приём и списание сырья, списание брака"),
    MANAGER("Менеджер", "справочники и удаление"),
    ADMIN("Администратор", "всё, включая пользователей");

    private final String title;
    private final String description;

    Role(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}

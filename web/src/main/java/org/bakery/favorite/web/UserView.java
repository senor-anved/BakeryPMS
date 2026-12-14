package org.bakery.favorite.web;

import org.bakery.favorite.core.users.User;

/** Строка списка пользователей для JSP. */
public record UserView(Long id, String username, String role) {

    static UserView from(User user) {
        return new UserView(user.getId(), user.getUsername(), user.getRole().getTitle());
    }
}

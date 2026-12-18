package com.autocomfort.demo.users.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Достаёт id вошедшего сотрудника. Контроллеры передают его в команды
 * (кто провёл документ), поэтому сервисы не зависят от Spring Security
 * и их легко тестировать на подделках.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AppUserDetails get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails user) {
            return user;
        }
        throw new IllegalStateException("Нет вошедшего пользователя");
    }

    public static Long id() {
        return get().id();
    }
}

package com.autocomfort.demo.users.domain;

/** Сотрудник ← таблица app_user. Пароль хранится только как BCrypt-хеш (НФТ 3). */
public record User(
        Long id,
        String login,
        String passwordHash,
        String fullName,
        Role role
) {
}

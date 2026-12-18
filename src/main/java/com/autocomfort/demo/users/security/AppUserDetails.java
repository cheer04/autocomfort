package com.autocomfort.demo.users.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.autocomfort.demo.users.domain.Role;
import com.autocomfort.demo.users.domain.User;

/**
 * Вошедший сотрудник в том виде, в каком его хранит Spring Security.
 * Кроме логина и пароля здесь есть id: сервисы записывают его в posted_by,
 * created_by и seller_id. Роль превращается в право ROLE_xxx, его проверяют
 * {@code @PreAuthorize("hasRole('xxx')")} (ADR-013).
 */
public record AppUserDetails(
        Long id,
        String login,
        String passwordHash,
        String fullName,
        Role role
) implements UserDetails {

    public static AppUserDetails from(User user) {
        return new AppUserDetails(user.id(), user.login(), user.passwordHash(), user.fullName(), user.role());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return login;
    }

    public boolean is(String roleName) {
        return role.name().equals(roleName);
    }
}

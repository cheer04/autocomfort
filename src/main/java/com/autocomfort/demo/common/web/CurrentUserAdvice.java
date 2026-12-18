package com.autocomfort.demo.common.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.autocomfort.demo.users.security.AppUserDetails;

/**
 * Кладёт текущего пользователя в модель каждой страницы под именем {@code me}.
 * По его роли шаблон layout показывает меню (удобство, а не защита: ADR-013).
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute("me")
    public AppUserDetails me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails user) {
            return user;
        }
        return null;
    }
}

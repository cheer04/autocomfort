package com.autocomfort.demo.users.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import com.autocomfort.demo.users.security.AppUserDetails;
import com.autocomfort.demo.users.security.CurrentUser;

/** После входа отправляет сотрудника на его главный экран. */
@Controller
public class HomeController {

    @GetMapping("/")
    public String home() {
        AppUserDetails me = CurrentUser.get();
        return switch (me.role()) {
            case STOREKEEPER -> "redirect:/catalog";
            case SELLER -> "redirect:/sales/checkout";
            case MANAGER -> "redirect:/stock/report";
        };
    }
}

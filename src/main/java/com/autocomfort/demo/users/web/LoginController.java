package com.autocomfort.demo.users.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** S01 «Вход». Сам POST /login обрабатывает Spring Security. */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** Сюда Spring Security пересылает, когда не хватает прав. */
    @RequestMapping("/403")
    public String forbidden() {
        return "error/403";
    }
}

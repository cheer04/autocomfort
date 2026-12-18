package com.autocomfort.demo.common.web;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.common.NotFoundException;

/**
 * Превращает исключения сервисов в понятные страницы. Страницы документов
 * (приёмка, списание, касса, возврат) ловят BusinessRuleException сами, чтобы
 * показать ошибку рядом с формой и не потерять строки (ADR-012). Сюда попадает
 * всё остальное. AccessDeniedException здесь не перехватывается: её обрабатывает
 * Spring Security и показывает страницу 403.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessRuleException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public String businessRule(BusinessRuleException e, Model model) {
        model.addAttribute("message", e.getMessage());
        return "error/business";
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException e, Model model) {
        model.addAttribute("message", e.getMessage());
        return "error/404";
    }
}

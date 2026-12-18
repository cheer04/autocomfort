package com.autocomfort.demo.sales.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.sales.service.SaleService;
import com.autocomfort.demo.sales.service.ShiftService;
import com.autocomfort.demo.users.security.CurrentUser;

/** Касса (S07): набрать чек и провести продажу. Без открытой смены — на страницу смены. */
@Controller
@RequestMapping("/sales/checkout")
public class CheckoutController {

    private final SaleService saleService;
    private final ShiftService shiftService;

    public CheckoutController(SaleService saleService, ShiftService shiftService) {
        this.saleService = saleService;
        this.shiftService = shiftService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SELLER')")
    public String page(Model model) {
        if (shiftService.currentOpen(CurrentUser.id()).isEmpty()) {
            return "redirect:/sales/shift";
        }
        model.addAttribute("form", new SaleForm());
        return "sales/checkout";
    }

    @PostMapping
    public String post(@ModelAttribute("form") SaleForm form, Model model, RedirectAttributes redirect) {
        try {
            Long id = saleService.post(form.toCommand(), CurrentUser.id());
            redirect.addFlashAttribute("success", "Продажа проведена");
            return "redirect:/sales/sales/" + id;
        } catch (BusinessRuleException e) {
            model.addAttribute("error", e.getMessage());
            return "sales/checkout";
        }
    }
}

package com.autocomfort.demo.sales.web;

import java.util.Optional;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.sales.domain.Shift;
import com.autocomfort.demo.sales.service.SaleService;
import com.autocomfort.demo.sales.service.ShiftService;
import com.autocomfort.demo.sales.service.ShiftSummary;
import com.autocomfort.demo.users.security.CurrentUser;

/** Смена (UC-06): открыть, посмотреть итоги, закрыть. */
@Controller
@RequestMapping("/sales/shift")
public class ShiftController {

    private final ShiftService shiftService;
    private final SaleService saleService;

    public ShiftController(ShiftService shiftService, SaleService saleService) {
        this.shiftService = shiftService;
        this.saleService = saleService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SELLER')")
    public String page(Model model) {
        Long sellerId = CurrentUser.id();
        Optional<Shift> open = shiftService.currentOpen(sellerId);
        if (open.isPresent()) {
            model.addAttribute("summary", shiftService.summary(open.get().id()));
            model.addAttribute("sales", saleService.salesOfShift(open.get().id()));
        }
        model.addAttribute("recent", shiftService.recent(sellerId));
        return "sales/shift";
    }

    @PostMapping("/open")
    public String open(RedirectAttributes redirect) {
        try {
            shiftService.open(CurrentUser.id());
            redirect.addFlashAttribute("success", "Смена открыта");
            return "redirect:/sales/checkout";
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/sales/shift";
        }
    }

    @PostMapping("/close")
    public String close(RedirectAttributes redirect) {
        try {
            ShiftSummary s = shiftService.close(CurrentUser.id());
            redirect.addFlashAttribute("success", "Смена закрыта. Чеков: " + s.salesCount()
                    + ", выручка за вычетом возвратов: " + s.cash() + " ₽");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/sales/shift";
    }
}

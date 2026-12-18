package com.autocomfort.demo.stock.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.stock.service.ReceiptService;
import com.autocomfort.demo.stock.service.SupplierService;
import com.autocomfort.demo.users.security.CurrentUser;

/**
 * Приёмка: форма (S05) → POST → редирект на страницу документа (S09).
 * Post/Redirect/Get: обновление страницы после проведения не проведёт
 * документ второй раз (ADR-012).
 */
@Controller
@RequestMapping("/stock/receipts")
public class ReceiptController {

    private final ReceiptService receiptService;
    private final SupplierService supplierService;

    public ReceiptController(ReceiptService receiptService, SupplierService supplierService) {
        this.receiptService = receiptService;
        this.supplierService = supplierService;
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('STOREKEEPER')")
    public String newForm(Model model) {
        model.addAttribute("form", new ReceiptForm());
        return showForm(model);
    }

    @PostMapping("/new")
    public String post(@ModelAttribute("form") ReceiptForm form, Model model, RedirectAttributes redirect) {
        try {
            Long id = receiptService.post(form.toCommand(), CurrentUser.id());
            redirect.addFlashAttribute("success", "Приёмка проведена");
            return "redirect:/stock/receipts/" + id;
        } catch (BusinessRuleException e) {
            // Транзакция уже откатилась; показываем форму с теми же строками и ошибкой.
            model.addAttribute("error", e.getMessage());
            return showForm(model);
        }
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("doc", receiptService.view(id));
        return "document/view";
    }

    private String showForm(Model model) {
        model.addAttribute("suppliers", supplierService.findAll());
        return "stock/receipt-form";
    }
}

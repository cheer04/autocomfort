package com.autocomfort.demo.sales.web;

import java.util.List;
import java.util.Optional;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.common.web.LineForm;
import com.autocomfort.demo.sales.domain.Sale;
import com.autocomfort.demo.sales.service.ReturnService;
import com.autocomfort.demo.sales.service.ReturnableLine;
import com.autocomfort.demo.sales.service.SaleService;
import com.autocomfort.demo.users.security.CurrentUser;

/** Возврат покупателя (S11): найти чек по номеру → отметить, что возвращают → провести. */
@Controller
@RequestMapping("/sales/returns")
public class ReturnController {

    private final ReturnService returnService;
    private final SaleService saleService;

    public ReturnController(ReturnService returnService, SaleService saleService) {
        this.returnService = returnService;
        this.saleService = saleService;
    }

    @GetMapping
    @PreAuthorize("hasRole('SELLER')")
    public String find(@RequestParam(required = false) String number, Model model) {
        model.addAttribute("number", number);
        if (number != null && !number.isBlank()) {
            Optional<Sale> sale = saleService.findByNumber(number);
            if (sale.isPresent()) {
                return "redirect:/sales/returns/new?saleId=" + sale.get().id();
            }
            model.addAttribute("error", "Чек «" + number.trim() + "» не найден");
        }
        return "sales/return-find";
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('SELLER')")
    public String newForm(@RequestParam Long saleId, Model model) {
        ReturnForm form = new ReturnForm();
        form.setSaleId(saleId);
        for (ReturnableLine line : returnService.returnable(saleId)) {
            form.getLines().add(new LineForm(line.productId(), line.article() + " — " + line.name(),
                    line.unitCode(), null, line.price()));
        }
        model.addAttribute("form", form);
        return showForm(saleId, model);
    }

    @PostMapping("/new")
    public String post(@ModelAttribute("form") ReturnForm form, Model model, RedirectAttributes redirect) {
        try {
            Long id = returnService.post(form.toCommand(), CurrentUser.id());
            redirect.addFlashAttribute("success", "Возврат проведён");
            return "redirect:/sales/returns/" + id;
        } catch (BusinessRuleException e) {
            model.addAttribute("error", e.getMessage());
            return showForm(form.getSaleId(), model);
        }
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("doc", returnService.view(id));
        return "document/view";
    }

    private String showForm(Long saleId, Model model) {
        Sale sale = saleService.get(saleId);
        List<ReturnableLine> returnable = returnService.returnable(saleId);
        model.addAttribute("sale", sale);
        model.addAttribute("returnable", returnable);
        return "sales/return-form";
    }
}

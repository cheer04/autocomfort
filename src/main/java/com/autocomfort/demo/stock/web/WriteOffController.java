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
import com.autocomfort.demo.stock.domain.WriteOffReason;
import com.autocomfort.demo.stock.service.WriteOffService;
import com.autocomfort.demo.users.security.CurrentUser;

/** Списание: форма (S06) → POST → страница документа (S09). */
@Controller
@RequestMapping("/stock/write-offs")
public class WriteOffController {

    private final WriteOffService writeOffService;

    public WriteOffController(WriteOffService writeOffService) {
        this.writeOffService = writeOffService;
    }

    @GetMapping("/new")
    @PreAuthorize("hasRole('STOREKEEPER')")
    public String newForm(Model model) {
        model.addAttribute("form", new WriteOffForm());
        return showForm(model);
    }

    @PostMapping("/new")
    public String post(@ModelAttribute("form") WriteOffForm form, Model model, RedirectAttributes redirect) {
        try {
            Long id = writeOffService.post(form.toCommand(), CurrentUser.id());
            redirect.addFlashAttribute("success", "Списание проведено");
            return "redirect:/stock/write-offs/" + id;
        } catch (BusinessRuleException e) {
            model.addAttribute("error", e.getMessage());
            return showForm(model);
        }
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("doc", writeOffService.view(id));
        return "document/view";
    }

    private String showForm(Model model) {
        model.addAttribute("reasons", WriteOffReason.values());
        return "stock/write-off-form";
    }
}

package com.autocomfort.demo.sales.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.autocomfort.demo.sales.repository.SaleRepository.SaleSummaryRow;
import com.autocomfort.demo.sales.service.SaleService;

/** Страница чека (S09) и продажи за день для руководителя. */
@Controller
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @GetMapping("/sales/sales/{id}")
    public String view(@PathVariable Long id, Model model) {
        model.addAttribute("doc", saleService.view(id));
        model.addAttribute("returnUrl", "/sales/returns/new?saleId=" + id);
        return "document/view";
    }

    @GetMapping("/sales/report")
    public String report(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         Model model) {
        LocalDate day = date == null ? LocalDate.now() : date;
        List<SaleSummaryRow> rows = saleService.salesOn(day);
        model.addAttribute("date", day);
        model.addAttribute("rows", rows);
        model.addAttribute("total", rows.stream().map(SaleSummaryRow::total).reduce(BigDecimal.ZERO, BigDecimal::add));
        return "sales/report";
    }
}

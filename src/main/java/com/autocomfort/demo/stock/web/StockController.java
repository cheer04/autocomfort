package com.autocomfort.demo.stock.web;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.autocomfort.demo.catalog.service.ProductService;
import com.autocomfort.demo.stock.service.StockReportService;
import com.autocomfort.demo.stock.service.StockService;

/** Журнал движений товара (S08) и остатки на дату (S10). */
@Controller
public class StockController {

    private final StockReportService reportService;
    private final StockService stockService;
    private final ProductService productService;

    public StockController(StockReportService reportService, StockService stockService, ProductService productService) {
        this.reportService = reportService;
        this.stockService = stockService;
        this.productService = productService;
    }

    @GetMapping("/stock/products/{id}/movements")
    public String movements(@PathVariable Long id, Model model) {
        model.addAttribute("rows", reportService.movements(id));
        model.addAttribute("product", productService.info(id));
        model.addAttribute("balance", stockService.balanceOf(id));
        return "stock/movements";
    }

    @GetMapping("/stock/report")
    public String report(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         Model model) {
        LocalDate day = date == null ? LocalDate.now() : date;
        model.addAttribute("report", reportService.balancesOn(day));
        return "stock/report";
    }
}

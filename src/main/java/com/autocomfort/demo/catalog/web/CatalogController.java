package com.autocomfort.demo.catalog.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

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

import com.autocomfort.demo.catalog.domain.ProductInfo;
import com.autocomfort.demo.catalog.service.CarService;
import com.autocomfort.demo.catalog.service.ProductService;
import com.autocomfort.demo.catalog.service.ReferenceService;
import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.stock.service.StockService;

/**
 * Каталог: поиск (S02), подбор по автомобилю, карточка товара (S03/S04).
 * Остатки берутся из модуля stock — контроллер вправе собрать страницу из
 * нескольких модулей (ADR-017), а сам каталог про остатки не знает.
 */
@Controller
@RequestMapping("/catalog")
public class CatalogController {

    private final ProductService productService;
    private final CarService carService;
    private final ReferenceService referenceService;
    private final StockService stockService;

    public CatalogController(ProductService productService, CarService carService,
                             ReferenceService referenceService, StockService stockService) {
        this.productService = productService;
        this.carService = carService;
        this.referenceService = referenceService;
        this.stockService = stockService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) Long makeId,
                       @RequestParam(required = false) Long modelId,
                       @RequestParam(required = false) Long generationId,
                       Model model) {
        List<ProductInfo> products;
        if (generationId != null) {
            products = productService.findCompatible(generationId);
        } else {
            products = productService.search(q);
        }
        Map<Long, BigDecimal> balances = stockService.balancesOf(products.stream().map(ProductInfo::id).toList());

        model.addAttribute("q", q);
        model.addAttribute("makeId", makeId);
        model.addAttribute("modelId", modelId);
        model.addAttribute("generationId", generationId);
        model.addAttribute("makes", carService.makes());
        model.addAttribute("models", carService.models(makeId));
        model.addAttribute("generations", carService.generations(modelId));
        model.addAttribute("products", products);
        model.addAttribute("balances", balances);
        model.addAttribute("searched", generationId != null || (q != null && !q.isBlank()));
        return "catalog/list";
    }

    @GetMapping("/products/{id}")
    public String card(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.info(id));
        model.addAttribute("balance", stockService.balanceOf(id));
        model.addAttribute("compatibility", productService.compatibilityLabels(id));
        return "catalog/card";
    }

    @GetMapping("/products/new")
    @PreAuthorize("hasRole('STOREKEEPER')")
    public String newForm(Model model) {
        model.addAttribute("form", new ProductForm());
        return showForm(null, model);
    }

    @PostMapping("/products/new")
    public String create(@ModelAttribute("form") ProductForm form, Model model, RedirectAttributes redirect) {
        try {
            Long id = productService.create(form.toCommand());
            redirect.addFlashAttribute("success", "Товар создан");
            return "redirect:/catalog/products/" + id;
        } catch (BusinessRuleException e) {
            model.addAttribute("error", e.getMessage());
            return showForm(null, model);
        }
    }

    @GetMapping("/products/{id}/edit")
    @PreAuthorize("hasRole('STOREKEEPER')")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", ProductForm.from(productService.get(id), productService.compatibleGenerationIds(id)));
        return showForm(id, model);
    }

    @PostMapping("/products/{id}/edit")
    public String update(@PathVariable Long id, @ModelAttribute("form") ProductForm form,
                         Model model, RedirectAttributes redirect) {
        try {
            productService.update(id, form.toCommand());
            redirect.addFlashAttribute("success", "Изменения сохранены");
            return "redirect:/catalog/products/" + id;
        } catch (BusinessRuleException e) {
            model.addAttribute("error", e.getMessage());
            return showForm(id, model);
        }
    }

    private String showForm(Long productId, Model model) {
        model.addAttribute("productId", productId);
        model.addAttribute("categories", referenceService.categories());
        model.addAttribute("brands", referenceService.brands());
        model.addAttribute("units", referenceService.units());
        model.addAttribute("generationOptions", carService.generationOptions());
        return "catalog/form";
    }
}

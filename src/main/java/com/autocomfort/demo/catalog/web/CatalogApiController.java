package com.autocomfort.demo.catalog.web;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.autocomfort.demo.catalog.domain.ProductInfo;
import com.autocomfort.demo.catalog.service.ProductService;
import com.autocomfort.demo.stock.service.StockService;

/**
 * JSON для скрипта document-lines.js: поиск товара при вводе строки документа
 * и поиск по отсканированному штрихкоду (ADR-018). Страницы при этом остаются
 * обычными HTML-формами; JSON только подсказывает.
 */
@RestController
@RequestMapping("/api/products")
public class CatalogApiController {

    private final ProductService productService;
    private final StockService stockService;

    public CatalogApiController(ProductService productService, StockService stockService) {
        this.productService = productService;
        this.stockService = stockService;
    }

    /** Что видит скрипт про товар. */
    public record ProductHit(Long id, String article, String name, String unitCode,
                             BigDecimal price, BigDecimal balance) {
    }

    @GetMapping
    public List<ProductHit> search(@RequestParam String q) {
        List<ProductInfo> found = productService.search(q).stream().limit(15).toList();
        Map<Long, BigDecimal> balances = stockService.balancesOf(found.stream().map(ProductInfo::id).toList());
        return found.stream().map(p -> toHit(p, balances.get(p.id()))).toList();
    }

    @GetMapping("/barcode/{code}")
    public ResponseEntity<ProductHit> byBarcode(@PathVariable String code) {
        return productService.findByBarcode(code)
                .map(p -> ResponseEntity.ok(toHit(p, stockService.balanceOf(p.id()))))
                .orElse(ResponseEntity.notFound().build());
    }

    private static ProductHit toHit(ProductInfo p, BigDecimal balance) {
        return new ProductHit(p.id(), p.article(), p.name(), p.unitCode(), p.retailPrice(), balance);
    }
}

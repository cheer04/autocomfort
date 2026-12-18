package com.autocomfort.demo.stock.web;

import java.math.BigDecimal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.autocomfort.demo.stock.service.StockService;

/** Текущий остаток товара — для подсказки в строке списания или чека. */
@RestController
public class StockApiController {

    private final StockService stockService;

    public StockApiController(StockService stockService) {
        this.stockService = stockService;
    }

    public record BalanceDto(Long productId, BigDecimal quantity) {
    }

    @GetMapping("/api/stock/{productId}")
    public BalanceDto balance(@PathVariable Long productId) {
        return new BalanceDto(productId, stockService.balanceOf(productId));
    }
}

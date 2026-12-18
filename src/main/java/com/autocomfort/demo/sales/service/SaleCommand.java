package com.autocomfort.demo.sales.service;

import java.math.BigDecimal;
import java.util.List;

/** Чек, который продавец хочет провести (UC-03). Цен здесь нет: их берёт сервис (П9). */
public record SaleCommand(List<Line> lines) {

    public record Line(Long productId, BigDecimal quantity) {
    }
}

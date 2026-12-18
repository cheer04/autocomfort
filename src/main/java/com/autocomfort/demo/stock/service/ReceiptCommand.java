package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;
import java.util.List;

/** Приёмка, которую товаровед хочет провести (UC-07). */
public record ReceiptCommand(Long supplierId, List<Line> lines) {

    public record Line(Long productId, BigDecimal quantity, BigDecimal purchasePrice) {
    }
}

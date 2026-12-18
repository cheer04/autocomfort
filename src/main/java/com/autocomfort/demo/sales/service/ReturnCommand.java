package com.autocomfort.demo.sales.service;

import java.math.BigDecimal;
import java.util.List;

/** Возврат по чеку (UC-04). Строки с нулём или пустым количеством пропускаются. */
public record ReturnCommand(Long saleId, String reason, List<Line> lines) {

    public record Line(Long productId, BigDecimal quantity) {
    }
}

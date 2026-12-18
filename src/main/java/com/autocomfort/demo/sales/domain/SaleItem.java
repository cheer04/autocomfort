package com.autocomfort.demo.sales.domain;

import java.math.BigDecimal;

/** Строка чека. price — снимок розничной цены на момент продажи (П9, ADR-005). */
public record SaleItem(Long id, Long saleId, Long productId, BigDecimal quantity, BigDecimal price) {
}

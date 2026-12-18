package com.autocomfort.demo.sales.service;

import java.math.BigDecimal;

/** Строка исходного чека с тем, сколько ещё можно вернуть: available = sold − returned (П7). */
public record ReturnableLine(
        Long productId,
        String article,
        String name,
        String unitCode,
        BigDecimal price,
        BigDecimal sold,
        BigDecimal returned,
        BigDecimal available
) {
}

package com.autocomfort.demo.sales.service;

import java.math.BigDecimal;

import com.autocomfort.demo.sales.domain.Shift;

/** Итоги смены: сколько продали и вернули. cash = продажи − возвраты. */
public record ShiftSummary(
        Shift shift,
        int salesCount,
        BigDecimal salesTotal,
        int returnsCount,
        BigDecimal returnsTotal
) {

    public BigDecimal cash() {
        return salesTotal.subtract(returnsTotal);
    }
}

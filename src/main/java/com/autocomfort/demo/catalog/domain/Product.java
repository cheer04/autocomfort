package com.autocomfort.demo.catalog.domain;

import java.math.BigDecimal;

/** Товар ← таблица product. Остатка здесь нет: он в модуле stock (ADR-008). */
public record Product(
        Long id,
        String article,
        String name,
        String barcode,
        Long categoryId,
        Long brandId,
        Long unitId,
        BigDecimal retailPrice
) {
}

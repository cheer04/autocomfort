package com.autocomfort.demo.catalog.domain;

import java.math.BigDecimal;

/**
 * Товар «для показа»: то, что другим модулям нужно напечатать в строке
 * документа или отчёта. Единица уже раскрыта в код («шт»).
 */
public record ProductInfo(
        Long id,
        String article,
        String name,
        String barcode,
        String unitCode,
        String categoryName,
        String brandName,
        BigDecimal retailPrice
) {
}

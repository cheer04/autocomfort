package com.autocomfort.demo.stock.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Строка страницы «Движения товара» (S08): движение + номер документа + остаток после него. */
public record MovementRow(
        LocalDateTime createdAt,
        MovementType type,
        Long documentId,
        String documentNumber,
        BigDecimal quantityChange,
        BigDecimal balanceAfter,
        String authorName
) {

    public String documentUrl() {
        return type.documentUrl(documentId);
    }
}

package com.autocomfort.demo.stock.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Строка журнала движений ← stock_movement. quantityChange со знаком:
 * плюс — приход, минус — расход. Журнал только дополняется (ADR-009).
 */
public record StockMovement(
        Long id,
        Long productId,
        BigDecimal quantityChange,
        MovementType type,
        LocalDateTime createdAt,
        Long createdBy,
        DocumentRef document
) {
}

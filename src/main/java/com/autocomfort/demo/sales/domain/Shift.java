package com.autocomfort.demo.sales.domain;

import java.time.LocalDateTime;

/**
 * Кассовая смена продавца ← shift. Продажи и возвраты возможны только
 * в открытой смене (П5); открытая смена у продавца одна (П6).
 */
public record Shift(Long id, Long sellerId, LocalDateTime openedAt, LocalDateTime closedAt, ShiftStatus status) {

    public boolean isOpen() {
        return status == ShiftStatus.OPEN;
    }
}

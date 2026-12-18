package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;

import com.autocomfort.demo.common.BusinessRuleException;

/** П1: остатка не хватает для расхода. */
public class InsufficientStockException extends BusinessRuleException {

    private final Long productId;
    private final BigDecimal requested;
    private final BigDecimal available;

    public InsufficientStockException(Long productId, BigDecimal requested, BigDecimal available) {
        this(productId, requested, available, "товар id=" + productId);
    }

    private InsufficientStockException(Long productId, BigDecimal requested, BigDecimal available, String what) {
        super("Недостаточно на складе: " + what + " — нужно " + Quantities.format(requested)
                + ", есть " + Quantities.format(available));
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }

    /** То же исключение, но с понятным названием товара в сообщении. */
    public InsufficientStockException withProductName(String productName) {
        return new InsufficientStockException(productId, requested, available, "«" + productName + "»");
    }

    public Long productId() {
        return productId;
    }

    public BigDecimal requested() {
        return requested;
    }

    public BigDecimal available() {
        return available;
    }
}

package com.autocomfort.demo.stock.domain;

import java.math.BigDecimal;

public record ReceiptItem(Long id, Long receiptId, Long productId, BigDecimal quantity, BigDecimal purchasePrice) {
}

package com.autocomfort.demo.stock.domain;

import java.math.BigDecimal;

public record WriteOffItem(
        Long id,
        Long writeOffId,
        Long productId,
        BigDecimal quantity) {
}

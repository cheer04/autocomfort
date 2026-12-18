package com.autocomfort.demo.sales.domain;

import java.math.BigDecimal;

/** Строка возврата. Цены нет: деньги возвращаются по цене из исходного чека. */
public record CustomerReturnItem(Long id, Long customerReturnId, Long productId, BigDecimal quantity) {
}

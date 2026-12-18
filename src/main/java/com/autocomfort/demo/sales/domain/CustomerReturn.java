package com.autocomfort.demo.sales.domain;

import java.time.LocalDateTime;

/** Возврат покупателя ← customer_return. Всегда ссылается на исходный чек (UC-04). */
public record CustomerReturn(Long id, String number, LocalDateTime postedAt, Long shiftId, Long saleId, String reason) {
}

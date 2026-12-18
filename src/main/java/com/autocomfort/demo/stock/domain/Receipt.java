package com.autocomfort.demo.stock.domain;

import java.time.LocalDateTime;

/** Приёмка ← receipt. Номер «П-n» выдаёт база (DEFAULT с последовательностью). */
public record Receipt(Long id, String number, LocalDateTime postedAt, Long supplierId, Long postedBy) {
}

package com.autocomfort.demo.sales.domain;

import java.time.LocalDateTime;

/** Чек ← sale. Номер «Ч-n» выдаёт база. Кто продал — видно через смену. */
public record Sale(Long id, String number, LocalDateTime postedAt, Long shiftId) {
}

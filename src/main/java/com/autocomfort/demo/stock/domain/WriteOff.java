package com.autocomfort.demo.stock.domain;

import java.time.LocalDateTime;

/** Списание ← write_off. Номер «С-n». */
public record WriteOff(Long id, String number, LocalDateTime postedAt, WriteOffReason reason, Long postedBy) {
}

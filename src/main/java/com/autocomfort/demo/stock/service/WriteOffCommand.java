package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;
import java.util.List;

import com.autocomfort.demo.stock.domain.WriteOffReason;

/** Списание, которое товаровед хочет провести (UC-08). */
public record WriteOffCommand(WriteOffReason reason, List<Line> lines) {

    public record Line(Long productId, BigDecimal quantity) {
    }
}

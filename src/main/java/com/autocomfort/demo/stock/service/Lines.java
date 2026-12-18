package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.autocomfort.demo.common.BusinessRuleException;

/** Общие проверки строк документа: есть хотя бы одна, товар выбран, количество > 0 (П10), без повторов. */
public final class Lines {

    private Lines() {
    }

    public record Check(Long productId, BigDecimal quantity) {
    }

    public static void validate(List<Check> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new BusinessRuleException("Добавьте хотя бы одну строку");
        }
        Set<Long> seen = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            Check line = lines.get(i);
            int n = i + 1;
            if (line.productId() == null) {
                throw new BusinessRuleException("Строка " + n + ": выберите товар");
            }
            if (line.quantity() == null || line.quantity().signum() <= 0) {
                throw new BusinessRuleException("Строка " + n + ": количество должно быть больше нуля");
            }
            if (line.quantity().stripTrailingZeros().scale() > 3) {
                throw new BusinessRuleException("Строка " + n + ": не больше трёх знаков после запятой");
            }
            if (!seen.add(line.productId())) {
                throw new BusinessRuleException("Строка " + n + ": этот товар уже есть в документе выше");
            }
        }
    }
}

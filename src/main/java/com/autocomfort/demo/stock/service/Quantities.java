package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;

/** Печать количества без хвоста нулей: 3.000 → «3», 1.500 → «1.5». */
public final class Quantities {

    private Quantities() {
    }

    public static String format(BigDecimal value) {
        if (value == null) {
            return "0";
        }
        return value.stripTrailingZeros().toPlainString();
    }
}

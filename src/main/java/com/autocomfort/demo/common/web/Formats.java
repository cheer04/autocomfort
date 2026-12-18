package com.autocomfort.demo.common.web;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

/**
 * Форматирование для шаблонов: {@code ${@fmt.money(x)}}. Через бин, потому что
 * Thymeleaf 3.1 из соображений безопасности не даёт вызывать статические методы.
 */
@Component("fmt")
public class Formats {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /** 1234.5 → «1 234,50 ₽». */
    public String money(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return decimal("#,##0.00").format(value.setScale(2, RoundingMode.HALF_UP)) + " ₽";
    }

    /** 3.000 → «3», 1.500 → «1,5». */
    public String qty(BigDecimal value) {
        if (value == null) {
            return "";
        }
        return decimal("#,##0.###").format(value);
    }

    /** Количество для поля ввода: без пробелов, с точкой («1.5»). */
    public String qtyInput(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    public String dateTime(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_TIME);
    }

    public String date(LocalDate value) {
        return value == null ? "" : value.format(DATE);
    }

    private static DecimalFormat decimal(String pattern) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator(' '); // неразрывный пробел: «1 234» не разорвётся
        return new DecimalFormat(pattern, symbols);
    }
}

package com.autocomfort.demo.common.view;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Данные для общей страницы просмотра документа (S09): приёмка, списание,
 * чек, возврат. Каждый модуль-владелец собирает её для своего документа.
 *
 * @param details строки «подпись: значение» под заголовком (поставщик, причина, смена…)
 * @param total   итог по документу или null, если у документа нет цен
 */
public record DocumentView(
        String title,
        String number,
        LocalDateTime postedAt,
        String authorName,
        List<Detail> details,
        List<Line> lines,
        boolean showPrices,
        BigDecimal total
) {

    public record Detail(String label, String value, String url) {

        public static Detail of(String label, String value) {
            return new Detail(label, value, null);
        }
    }

    public record Line(
            Long productId,
            String article,
            String name,
            String unitCode,
            BigDecimal quantity,
            BigDecimal price,
            BigDecimal sum
    ) {
    }
}

package com.autocomfort.demo.catalog.service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Что товаровед ввёл в карточке товара (UC-05). Одна команда для создания
 * и изменения: поля одинаковые.
 *
 * @param barcode       пусто или null — у товара нет штрихкода
 * @param generationIds поколения автомобилей, к которым подходит товар
 */
public record ProductCommand(
        String article,
        String name,
        String barcode,
        Long categoryId,
        Long brandId,
        Long unitId,
        BigDecimal retailPrice,
        List<Long> generationIds
) {
}

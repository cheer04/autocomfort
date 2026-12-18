package com.autocomfort.demo.common.web;

import java.math.BigDecimal;

/**
 * Одна строка документа в HTML-форме: поля lines[i].productId, lines[i].quantity…
 * label — подпись товара («W712/75 — Фильтр масляный»). Её присылает сама форма
 * (скрытое поле), чтобы при ошибке показать строки обратно без запросов к каталогу.
 */
public class LineForm {

    private Long productId;
    private String label;
    private String unitCode;
    private BigDecimal quantity;
    private BigDecimal price;

    public LineForm() {
    }

    public LineForm(Long productId, String label, String unitCode, BigDecimal quantity, BigDecimal price) {
        this.productId = productId;
        this.label = label;
        this.unitCode = unitCode;
        this.quantity = quantity;
        this.price = price;
    }

    /** Пустая строка (товар не выбран и ничего не введено) — её не отправляем в сервис. */
    public boolean isBlank() {
        return productId == null && quantity == null && price == null;
    }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getUnitCode() { return unitCode; }
    public void setUnitCode(String unitCode) { this.unitCode = unitCode; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
}

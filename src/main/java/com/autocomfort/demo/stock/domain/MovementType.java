package com.autocomfort.demo.stock.domain;

/**
 * Тип движения = вид документа, который его создал. Имена совпадают
 * с CHECK stock_movement_type_check (V5).
 */
public enum MovementType {
    RECEIPT("Приёмка", "/stock/receipts/"),
    WRITE_OFF("Списание", "/stock/write-offs/"),
    SALE("Продажа", "/sales/sales/"),
    CUSTOMER_RETURN("Возврат покупателя", "/sales/returns/");

    private final String label;
    private final String urlPrefix;

    MovementType(String label, String urlPrefix) {
        this.label = label;
        this.urlPrefix = urlPrefix;
    }

    public String label() {
        return label;
    }

    /** Адрес страницы документа — чтобы из журнала движений перейти к нему. */
    public String documentUrl(Long documentId) {
        return urlPrefix + documentId;
    }
}

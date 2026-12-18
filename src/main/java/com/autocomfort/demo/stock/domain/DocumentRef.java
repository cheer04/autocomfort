package com.autocomfort.demo.stock.domain;

/**
 * Ссылка на документ, создавший движение: какого он вида и какой у него id.
 * Модули sales и stock передают её в StockService, а тот сам решает, в какую
 * из четырёх колонок stock_movement записать id (ADR-011).
 */
public record DocumentRef(MovementType type, Long documentId) {

    public DocumentRef {
        if (type == null || documentId == null) {
            throw new IllegalArgumentException("Нужны и вид документа, и его id");
        }
    }

    public static DocumentRef receipt(Long id) {
        return new DocumentRef(MovementType.RECEIPT, id);
    }

    public static DocumentRef writeOff(Long id) {
        return new DocumentRef(MovementType.WRITE_OFF, id);
    }

    public static DocumentRef sale(Long id) {
        return new DocumentRef(MovementType.SALE, id);
    }

    public static DocumentRef customerReturn(Long id) {
        return new DocumentRef(MovementType.CUSTOMER_RETURN, id);
    }

    /** id для колонки указанного вида или null — так заполняются четыре FK. */
    public Long idFor(MovementType column) {
        return type == column ? documentId : null;
    }
}

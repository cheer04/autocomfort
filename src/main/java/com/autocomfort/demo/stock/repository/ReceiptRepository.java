package com.autocomfort.demo.stock.repository;

import java.util.List;
import java.util.Optional;

import com.autocomfort.demo.stock.domain.Receipt;
import com.autocomfort.demo.stock.domain.ReceiptItem;

public interface ReceiptRepository {

    /** Создать шапку приёмки; номер и время поставит база. Возвращает id. */
    Long insertHeader(Long supplierId, Long postedBy);

    void insertItem(ReceiptItem item);

    Optional<Receipt> findById(Long id);

    List<ReceiptItem> findItems(Long receiptId);
}

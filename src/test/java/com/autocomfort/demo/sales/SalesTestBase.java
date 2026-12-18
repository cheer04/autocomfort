package com.autocomfort.demo.sales;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.autocomfort.demo.stock.domain.DocumentRef;
import com.autocomfort.demo.stock.repository.ReceiptRepository;
import com.autocomfort.demo.stock.service.StockService;
import com.autocomfort.demo.support.TestData;

/**
 * Общая подготовка тестов продаж: закрыть смену, оставшуюся от другого теста,
 * и уметь быстро положить товар на склад (через настоящую приёмку,
 * чтобы движения ссылались на существующий документ).
 */
abstract class SalesTestBase {

    @Autowired protected TestData data;
    @Autowired protected StockService stockService;
    @Autowired protected ReceiptRepository receiptRepository;
    @Autowired protected JdbcClient jdbc;

    protected Long seller;

    @BeforeEach
    void resetShift() {
        data.closeShiftOf("seller");
        seller = data.userId("seller");
    }

    /** Новый товар с остатком quantity и ценой price. */
    protected Long productInStock(String quantity, String price) {
        Long product = data.newProduct(new BigDecimal(price));
        Long storekeeper = data.userId("storekeeper");
        Long receiptId = receiptRepository.insertHeader(data.supplierId(), storekeeper);
        receiptRepository.insertItem(new com.autocomfort.demo.stock.domain.ReceiptItem(
                null, receiptId, product, new BigDecimal(quantity), BigDecimal.ONE));
        stockService.increase(product, new BigDecimal(quantity), DocumentRef.receipt(receiptId), storekeeper);
        return product;
    }

    protected void setPrice(Long productId, String price) {
        jdbc.sql("UPDATE product SET retail_price = :p WHERE id = :id")
                .param("p", new BigDecimal(price))
                .param("id", productId)
                .update();
    }

    @SafeVarargs
    protected static <T> List<T> list(T... items) {
        return List.of(items);
    }
}

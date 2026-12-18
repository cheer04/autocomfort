package com.autocomfort.demo.stock.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.stock.domain.Receipt;
import com.autocomfort.demo.stock.domain.ReceiptItem;

@Repository
public class JdbcReceiptRepository implements ReceiptRepository {

    private final JdbcClient jdbc;

    public JdbcReceiptRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Long insertHeader(Long supplierId, Long postedBy) {
        return jdbc.sql("""
                INSERT INTO receipt (supplier_id, posted_by)
                VALUES (:supplierId, :postedBy)
                RETURNING id
                """)
                .param("supplierId", supplierId)
                .param("postedBy", postedBy)
                .query(Long.class)
                .single();
    }

    @Override
    public void insertItem(ReceiptItem item) {
        jdbc.sql("""
                INSERT INTO receipt_item (receipt_id, product_id, quantity, purchase_price)
                VALUES (:receiptId, :productId, :quantity, :purchasePrice)
                """)
                .param("receiptId", item.receiptId())
                .param("productId", item.productId())
                .param("quantity", item.quantity())
                .param("purchasePrice", item.purchasePrice())
                .update();
    }

    @Override
    public Optional<Receipt> findById(Long id) {
        return jdbc.sql("SELECT id, number, posted_at, supplier_id, posted_by FROM receipt WHERE id = :id")
                .param("id", id)
                .query(Receipt.class)
                .optional();
    }

    @Override
    public List<ReceiptItem> findItems(Long receiptId) {
        return jdbc.sql("""
                SELECT id, receipt_id, product_id, quantity, purchase_price
                FROM receipt_item
                WHERE receipt_id = :receiptId
                ORDER BY id
                """)
                .param("receiptId", receiptId)
                .query(ReceiptItem.class)
                .list();
    }
}

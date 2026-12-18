package com.autocomfort.demo.sales.repository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.sales.domain.CustomerReturn;
import com.autocomfort.demo.sales.domain.CustomerReturnItem;

@Repository
public class ReturnRepository {

    private final JdbcClient jdbc;

    public ReturnRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Long insertHeader(Long shiftId, Long saleId, String reason) {
        return jdbc.sql("""
                INSERT INTO customer_return (shift_id, sale_id, reason)
                VALUES (:shiftId, :saleId, :reason)
                RETURNING id
                """)
                .param("shiftId", shiftId)
                .param("saleId", saleId)
                .param("reason", reason)
                .query(Long.class)
                .single();
    }

    public void insertItem(CustomerReturnItem item) {
        jdbc.sql("""
                INSERT INTO customer_return_item (customer_return_id, product_id, quantity)
                VALUES (:returnId, :productId, :quantity)
                """)
                .param("returnId", item.customerReturnId())
                .param("productId", item.productId())
                .param("quantity", item.quantity())
                .update();
    }

    public Optional<CustomerReturn> findById(Long id) {
        return jdbc.sql("SELECT id, number, posted_at, shift_id, sale_id, reason FROM customer_return WHERE id = :id")
                .param("id", id)
                .query(CustomerReturn.class)
                .optional();
    }

    public List<CustomerReturnItem> findItems(Long returnId) {
        return jdbc.sql("""
                SELECT id, customer_return_id, product_id, quantity
                FROM customer_return_item
                WHERE customer_return_id = :returnId
                ORDER BY id
                """)
                .param("returnId", returnId)
                .query(CustomerReturnItem.class)
                .list();
    }

    public List<CustomerReturn> findBySale(Long saleId) {
        return jdbc.sql("""
                SELECT id, number, posted_at, shift_id, sale_id, reason
                FROM customer_return
                WHERE sale_id = :saleId
                ORDER BY posted_at
                """)
                .param("saleId", saleId)
                .query(CustomerReturn.class)
                .list();
    }

    /** Сколько каждого товара уже вернули по чеку (для П7). */
    public Map<Long, BigDecimal> returnedQuantities(Long saleId) {
        Map<Long, BigDecimal> result = new HashMap<>();
        jdbc.sql("""
                SELECT cri.product_id, SUM(cri.quantity) AS quantity
                FROM customer_return cr
                JOIN customer_return_item cri ON cri.customer_return_id = cr.id
                WHERE cr.sale_id = :saleId
                GROUP BY cri.product_id
                """)
                .param("saleId", saleId)
                .query((rs, rowNum) -> result.put(rs.getLong("product_id"), rs.getBigDecimal("quantity")))
                .list();
        return result;
    }
}

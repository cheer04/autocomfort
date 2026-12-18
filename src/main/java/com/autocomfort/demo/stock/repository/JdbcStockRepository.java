package com.autocomfort.demo.stock.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.stock.domain.MovementRow;
import com.autocomfort.demo.stock.domain.MovementType;
import com.autocomfort.demo.stock.domain.StockMovement;

@Repository
public class JdbcStockRepository implements StockRepository {

    private final JdbcClient jdbc;

    public JdbcStockRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void insertMovement(StockMovement m) {
        // created_at не передаём: его ставит DEFAULT LOCALTIMESTAMP — время сервера БД.
        jdbc.sql("""
                INSERT INTO stock_movement (product_id, quantity_change, type, created_by,
                                            receipt_id, write_off_id, sale_id, customer_return_id)
                VALUES (:productId, :quantityChange, :type, :createdBy,
                        :receiptId, :writeOffId, :saleId, :customerReturnId)
                """)
                .param("productId", m.productId())
                .param("quantityChange", m.quantityChange())
                .param("type", m.type().name())
                .param("createdBy", m.createdBy())
                .param("receiptId", m.document().idFor(MovementType.RECEIPT))
                .param("writeOffId", m.document().idFor(MovementType.WRITE_OFF))
                .param("saleId", m.document().idFor(MovementType.SALE))
                .param("customerReturnId", m.document().idFor(MovementType.CUSTOMER_RETURN))
                .update();
    }

    @Override
    public void addToBalance(Long productId, BigDecimal quantity) {
        jdbc.sql("""
                INSERT INTO stock_balance (product_id, quantity)
                VALUES (:productId, :quantity)
                ON CONFLICT (product_id)
                DO UPDATE SET quantity = stock_balance.quantity + EXCLUDED.quantity
                """)
                .param("productId", productId)
                .param("quantity", quantity)
                .update();
    }

    @Override
    public boolean decreaseIfEnough(Long productId, BigDecimal quantity) {
        int updated = jdbc.sql("""
                UPDATE stock_balance
                SET quantity = quantity - :quantity
                WHERE product_id = :productId
                  AND quantity >= :quantity
                """)
                .param("productId", productId)
                .param("quantity", quantity)
                .update();
        return updated == 1;
    }

    @Override
    public Optional<BigDecimal> findBalance(Long productId) {
        return jdbc.sql("SELECT quantity FROM stock_balance WHERE product_id = :productId")
                .param("productId", productId)
                .query(BigDecimal.class)
                .optional();
    }

    @Override
    public Map<Long, BigDecimal> findBalances(Collection<Long> productIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (productIds.isEmpty()) {
            return result;
        }
        jdbc.sql("SELECT product_id, quantity FROM stock_balance WHERE product_id IN (:ids)")
                .param("ids", productIds)
                .query((rs, rowNum) -> result.put(rs.getLong("product_id"), rs.getBigDecimal("quantity")))
                .list();
        return result;
    }

    @Override
    public BigDecimal sumMovements(Long productId) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(quantity_change), 0)
                FROM stock_movement
                WHERE product_id = :productId
                """)
                .param("productId", productId)
                .query(BigDecimal.class)
                .single();
    }

    @Override
    public List<MovementRow> movementsOf(Long productId) {
        // Остаток после каждого движения считает оконная функция: сумма всех
        // движений товара от первого до текущего включительно.
        return jdbc.sql("""
                SELECT m.created_at, m.type, m.quantity_change,
                       SUM(m.quantity_change) OVER (ORDER BY m.created_at, m.id) AS balance_after,
                       COALESCE(m.receipt_id, m.write_off_id, m.sale_id, m.customer_return_id) AS document_id,
                       COALESCE(r.number, w.number, s.number, cr.number) AS document_number,
                       u.full_name AS author_name
                FROM stock_movement m
                JOIN app_user u             ON u.id  = m.created_by
                LEFT JOIN receipt r         ON r.id  = m.receipt_id
                LEFT JOIN write_off w       ON w.id  = m.write_off_id
                LEFT JOIN sale s            ON s.id  = m.sale_id
                LEFT JOIN customer_return cr ON cr.id = m.customer_return_id
                WHERE m.product_id = :productId
                ORDER BY m.created_at DESC, m.id DESC
                """)
                .param("productId", productId)
                .query((rs, rowNum) -> new MovementRow(
                        rs.getTimestamp("created_at").toLocalDateTime(),
                        MovementType.valueOf(rs.getString("type")),
                        rs.getLong("document_id"),
                        rs.getString("document_number"),
                        rs.getBigDecimal("quantity_change"),
                        rs.getBigDecimal("balance_after"),
                        rs.getString("author_name")))
                .list();
    }

    @Override
    public Map<Long, BigDecimal> balancesOn(LocalDate date) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        jdbc.sql("""
                SELECT product_id, SUM(quantity_change) AS quantity
                FROM stock_movement
                WHERE created_at < :nextDay
                GROUP BY product_id
                """)
                .param("nextDay", date.plusDays(1).atStartOfDay())
                .query((rs, rowNum) -> result.put(rs.getLong("product_id"), rs.getBigDecimal("quantity")))
                .list();
        return result;
    }
}

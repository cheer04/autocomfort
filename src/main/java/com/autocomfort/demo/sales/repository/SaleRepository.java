package com.autocomfort.demo.sales.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.sales.domain.Sale;
import com.autocomfort.demo.sales.domain.SaleItem;

@Repository
public class SaleRepository {

    private final JdbcClient jdbc;

    public SaleRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Long insertHeader(Long shiftId) {
        return jdbc.sql("INSERT INTO sale (shift_id) VALUES (:shiftId) RETURNING id")
                .param("shiftId", shiftId)
                .query(Long.class)
                .single();
    }

    public void insertItem(SaleItem item) {
        jdbc.sql("""
                INSERT INTO sale_item (sale_id, product_id, quantity, price)
                VALUES (:saleId, :productId, :quantity, :price)
                """)
                .param("saleId", item.saleId())
                .param("productId", item.productId())
                .param("quantity", item.quantity())
                .param("price", item.price())
                .update();
    }

    public Optional<Sale> findById(Long id) {
        return jdbc.sql("SELECT id, number, posted_at, shift_id FROM sale WHERE id = :id")
                .param("id", id)
                .query(Sale.class)
                .optional();
    }

    /**
     * Найти чек и заблокировать его строку до конца транзакции. Два одновременных
     * возврата по одному чеку выполнятся по очереди, и второй увидит первый (П7).
     */
    public Optional<Sale> lockById(Long id) {
        return jdbc.sql("SELECT id, number, posted_at, shift_id FROM sale WHERE id = :id FOR UPDATE")
                .param("id", id)
                .query(Sale.class)
                .optional();
    }

    public Optional<Sale> findByNumber(String number) {
        return jdbc.sql("SELECT id, number, posted_at, shift_id FROM sale WHERE number = :number")
                .param("number", number)
                .query(Sale.class)
                .optional();
    }

    public List<SaleItem> findItems(Long saleId) {
        return jdbc.sql("""
                SELECT id, sale_id, product_id, quantity, price
                FROM sale_item
                WHERE sale_id = :saleId
                ORDER BY id
                """)
                .param("saleId", saleId)
                .query(SaleItem.class)
                .list();
    }

    /** Строка отчёта о продажах за день. */
    public record SaleSummaryRow(Long id, String number, java.time.LocalDateTime postedAt,
                                 String sellerName, int lines, BigDecimal total) {
    }

    public List<SaleSummaryRow> summariesOn(LocalDate date) {
        return jdbc.sql("""
                SELECT s.id, s.number, s.posted_at, u.full_name AS seller_name,
                       COUNT(si.id) AS lines,
                       COALESCE(SUM(si.quantity * si.price), 0) AS total
                FROM sale s
                JOIN shift sh      ON sh.id = s.shift_id
                JOIN app_user u    ON u.id = sh.seller_id
                LEFT JOIN sale_item si ON si.sale_id = s.id
                WHERE s.posted_at >= :from AND s.posted_at < :to
                GROUP BY s.id, s.number, s.posted_at, u.full_name
                ORDER BY s.posted_at
                """)
                .param("from", date.atStartOfDay())
                .param("to", date.plusDays(1).atStartOfDay())
                .query(SaleSummaryRow.class)
                .list();
    }

    public List<SaleSummaryRow> summariesOfShift(Long shiftId) {
        return jdbc.sql("""
                SELECT s.id, s.number, s.posted_at, u.full_name AS seller_name,
                       COUNT(si.id) AS lines,
                       COALESCE(SUM(si.quantity * si.price), 0) AS total
                FROM sale s
                JOIN shift sh      ON sh.id = s.shift_id
                JOIN app_user u    ON u.id = sh.seller_id
                LEFT JOIN sale_item si ON si.sale_id = s.id
                WHERE s.shift_id = :shiftId
                GROUP BY s.id, s.number, s.posted_at, u.full_name
                ORDER BY s.posted_at DESC
                """)
                .param("shiftId", shiftId)
                .query(SaleSummaryRow.class)
                .list();
    }
}

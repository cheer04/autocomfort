package com.autocomfort.demo.sales.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.sales.domain.Shift;
import com.autocomfort.demo.sales.domain.ShiftStatus;

@Repository
public class ShiftRepository {

    private static final String COLUMNS = "id, seller_id, opened_at, closed_at, status";

    private final JdbcClient jdbc;

    public ShiftRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Открыть смену. Если у продавца уже есть открытая, частичный уникальный
     * индекс shift_one_open_per_seller_idx не даст вставить вторую (П6) —
     * Spring превратит ошибку в DuplicateKeyException.
     */
    public Long open(Long sellerId) {
        return jdbc.sql("INSERT INTO shift (seller_id) VALUES (:sellerId) RETURNING id")
                .param("sellerId", sellerId)
                .query(Long.class)
                .single();
    }

    public Optional<Shift> findOpenBySeller(Long sellerId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM shift WHERE seller_id = :sellerId AND status = 'OPEN'")
                .param("sellerId", sellerId)
                .query(Shift.class)
                .optional();
    }

    /**
     * То же, но с блокировкой строки смены до конца транзакции (FOR UPDATE):
     * пока проводится чек, закрыть эту смену нельзя — закрытие подождёт.
     */
    public Optional<Shift> lockOpenBySeller(Long sellerId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM shift WHERE seller_id = :sellerId AND status = 'OPEN' FOR UPDATE")
                .param("sellerId", sellerId)
                .query(Shift.class)
                .optional();
    }

    public Optional<Shift> findById(Long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM shift WHERE id = :id")
                .param("id", id)
                .query(Shift.class)
                .optional();
    }

    /** @return true — закрыли; false — смена уже была закрыта */
    public boolean close(Long id) {
        return jdbc.sql("""
                UPDATE shift
                SET status = :closed, closed_at = LOCALTIMESTAMP
                WHERE id = :id AND status = 'OPEN'
                """)
                .param("closed", ShiftStatus.CLOSED.name())
                .param("id", id)
                .update() == 1;
    }

    public List<Shift> recentBySeller(Long sellerId, int limit) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM shift WHERE seller_id = :sellerId ORDER BY opened_at DESC LIMIT :limit")
                .param("sellerId", sellerId)
                .param("limit", limit)
                .query(Shift.class)
                .list();
    }

    /** Сумма продаж смены по ценам чеков. */
    public BigDecimal salesTotal(Long shiftId) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(si.quantity * si.price), 0)
                FROM sale s JOIN sale_item si ON si.sale_id = s.id
                WHERE s.shift_id = :shiftId
                """)
                .param("shiftId", shiftId)
                .query(BigDecimal.class)
                .single();
    }

    /** Сумма возвратов смены — по ценам исходных чеков. */
    public BigDecimal returnsTotal(Long shiftId) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(cri.quantity * si.price), 0)
                FROM customer_return cr
                JOIN customer_return_item cri ON cri.customer_return_id = cr.id
                JOIN sale_item si ON si.sale_id = cr.sale_id AND si.product_id = cri.product_id
                WHERE cr.shift_id = :shiftId
                """)
                .param("shiftId", shiftId)
                .query(BigDecimal.class)
                .single();
    }

    public int salesCount(Long shiftId) {
        return jdbc.sql("SELECT COUNT(*) FROM sale WHERE shift_id = :shiftId")
                .param("shiftId", shiftId)
                .query(Integer.class)
                .single();
    }

    public int returnsCount(Long shiftId) {
        return jdbc.sql("SELECT COUNT(*) FROM customer_return WHERE shift_id = :shiftId")
                .param("shiftId", shiftId)
                .query(Integer.class)
                .single();
    }
}

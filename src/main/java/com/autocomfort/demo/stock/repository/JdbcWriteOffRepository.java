package com.autocomfort.demo.stock.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.stock.domain.WriteOff;
import com.autocomfort.demo.stock.domain.WriteOffItem;
import com.autocomfort.demo.stock.domain.WriteOffReason;

@Repository
public class JdbcWriteOffRepository implements WriteOffRepository {

    private final JdbcClient jdbc;

    public JdbcWriteOffRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Long insertHeader(WriteOffReason reason, Long postedBy) {
        return jdbc.sql("""
                INSERT INTO write_off (reason, posted_by)
                VALUES (:reason, :postedBy)
                RETURNING id
                """)
                .param("reason", reason.name())
                .param("postedBy", postedBy)
                .query(Long.class)
                .single();
    }

    @Override
    public void insertItem(WriteOffItem item) {
        jdbc.sql("""
                INSERT INTO write_off_item (write_off_id, product_id, quantity)
                VALUES (:writeOffId, :productId, :quantity)
                """)
                .param("writeOffId", item.writeOffId())
                .param("productId", item.productId())
                .param("quantity", item.quantity())
                .update();
    }

    @Override
    public Optional<WriteOff> findById(Long id) {
        return jdbc.sql("SELECT id, number, posted_at, reason, posted_by FROM write_off WHERE id = :id")
                .param("id", id)
                .query((rs, rowNum) -> new WriteOff(
                        rs.getLong("id"),
                        rs.getString("number"),
                        rs.getTimestamp("posted_at").toLocalDateTime(),
                        WriteOffReason.valueOf(rs.getString("reason")),
                        rs.getLong("posted_by")))
                .optional();
    }

    @Override
    public List<WriteOffItem> findItems(Long writeOffId) {
        return jdbc.sql("""
                SELECT id, write_off_id, product_id, quantity
                FROM write_off_item
                WHERE write_off_id = :writeOffId
                ORDER BY id
                """)
                .param("writeOffId", writeOffId)
                .query(WriteOffItem.class)
                .list();
    }
}

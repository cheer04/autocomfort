package com.autocomfort.demo.support;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Помощник для интеграционных тестов: id seed-пользователей и свежие товары.
 * <p>
 * Тесты не откатывают свои изменения (иначе нельзя проверить откат самого
 * сервиса), поэтому каждый тест создаёт СВОЙ товар с уникальным артикулом —
 * и не зависит от того, что сделали тесты до него.
 */
@TestComponent
public class TestData {

    private final JdbcClient jdbc;

    public TestData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** id пользователя из V2 (storekeeper, seller, manager). */
    public Long userId(String login) {
        return jdbc.sql("SELECT id FROM app_user WHERE login = :login")
                .param("login", login)
                .query(Long.class)
                .single();
    }

    public Long supplierId() {
        return jdbc.sql("SELECT MIN(id) FROM supplier").query(Long.class).single();
    }

    public Long unitId(String code) {
        return jdbc.sql("SELECT id FROM unit WHERE code = :code").param("code", code).query(Long.class).single();
    }

    /** Новый товар в шт с уникальным артикулом, без остатка. */
    public Long newProduct(BigDecimal price) {
        return jdbc.sql("""
                INSERT INTO product (article, name, category_id, brand_id, unit_id, retail_price)
                VALUES (:article, 'Тестовый товар',
                        (SELECT MIN(id) FROM category), (SELECT MIN(id) FROM brand),
                        (SELECT id FROM unit WHERE code = 'шт'), :price)
                RETURNING id
                """)
                .param("article", uniqueArticle())
                .param("price", price)
                .query(Long.class)
                .single();
    }

    public Long newProduct() {
        return newProduct(new BigDecimal("100.00"));
    }

    public String uniqueArticle() {
        return "T-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public int count(String table) {
        // Имя таблицы подставляется в текст запроса: только для тестов и только с константами.
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Integer.class).single();
    }

    /** Закрыть открытую смену продавца, если она осталась от другого теста. */
    public void closeShiftOf(String login) {
        jdbc.sql("UPDATE shift SET status = 'CLOSED', closed_at = LOCALTIMESTAMP WHERE seller_id = :id AND status = 'OPEN'")
                .param("id", userId(login))
                .update();
    }
}

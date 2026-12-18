package com.autocomfort.demo.catalog.repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.autocomfort.demo.catalog.domain.Product;
import com.autocomfort.demo.catalog.domain.ProductInfo;

@Repository
public class JdbcProductRepository implements ProductRepository {

    private static final String PRODUCT_COLUMNS =
            "id, article, name, barcode, category_id, brand_id, unit_id, retail_price";

    /** Общая часть запросов «товар для показа»: товар + единица, категория, бренд. */
    private static final String INFO_SELECT = """
            SELECT p.id, p.article, p.name, p.barcode, u.code AS unit_code,
                   c.name AS category_name, b.name AS brand_name, p.retail_price
            FROM product p
            JOIN unit u     ON u.id = p.unit_id
            JOIN category c ON c.id = p.category_id
            JOIN brand b    ON b.id = p.brand_id
            """;

    private final JdbcClient jdbc;

    public JdbcProductRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Long insert(Product product) {
        return jdbc.sql("""
                INSERT INTO product (article, name, barcode, category_id, brand_id, unit_id, retail_price)
                VALUES (:article, :name, :barcode, :categoryId, :brandId, :unitId, :retailPrice)
                RETURNING id
                """)
                .param("article", product.article())
                .param("name", product.name())
                .param("barcode", product.barcode())
                .param("categoryId", product.categoryId())
                .param("brandId", product.brandId())
                .param("unitId", product.unitId())
                .param("retailPrice", product.retailPrice())
                .query(Long.class)
                .single();
    }

    @Override
    public void update(Product product) {
        jdbc.sql("""
                UPDATE product
                SET article = :article, name = :name, barcode = :barcode,
                    category_id = :categoryId, brand_id = :brandId, unit_id = :unitId,
                    retail_price = :retailPrice
                WHERE id = :id
                """)
                .param("id", product.id())
                .param("article", product.article())
                .param("name", product.name())
                .param("barcode", product.barcode())
                .param("categoryId", product.categoryId())
                .param("brandId", product.brandId())
                .param("unitId", product.unitId())
                .param("retailPrice", product.retailPrice())
                .update();
    }

    @Override
    public Optional<Product> findById(Long id) {
        return jdbc.sql("SELECT " + PRODUCT_COLUMNS + " FROM product WHERE id = :id")
                .param("id", id)
                .query(this::mapProduct)
                .optional();
    }

    @Override
    public Optional<Product> findByArticle(String article) {
        return jdbc.sql("SELECT " + PRODUCT_COLUMNS + " FROM product WHERE article = :article")
                .param("article", article)
                .query(this::mapProduct)
                .optional();
    }

    @Override
    public Optional<Product> findByBarcode(String barcode) {
        return jdbc.sql("SELECT " + PRODUCT_COLUMNS + " FROM product WHERE barcode = :barcode")
                .param("barcode", barcode)
                .query(this::mapProduct)
                .optional();
    }

    @Override
    public List<ProductInfo> findInfoByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(INFO_SELECT + " WHERE p.id IN (:ids) ORDER BY p.article")
                .param("ids", ids)
                .query(this::mapInfo)
                .list();
    }

    @Override
    public List<ProductInfo> search(String query, int limit) {
        // % и _ в ILIKE — служебные символы, экранируем их, чтобы «5%» искалось буквально.
        String escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return jdbc.sql(INFO_SELECT + """
                WHERE p.article ILIKE :pattern
                   OR p.name    ILIKE :pattern
                   OR p.barcode = :exact
                ORDER BY p.article
                LIMIT :limit
                """)
                .param("pattern", "%" + escaped + "%")
                .param("exact", query)
                .param("limit", limit)
                .query(this::mapInfo)
                .list();
    }

    @Override
    public List<ProductInfo> findByGeneration(Long generationId) {
        return jdbc.sql(INFO_SELECT + """
                JOIN product_compatibility pc ON pc.product_id = p.id
                WHERE pc.car_generation_id = :generationId
                ORDER BY c.name, p.article
                """)
                .param("generationId", generationId)
                .query(this::mapInfo)
                .list();
    }

    @Override
    public Map<Long, BigDecimal> currentPrices(Collection<Long> ids) {
        Map<Long, BigDecimal> prices = new HashMap<>();
        if (ids.isEmpty()) {
            return prices;
        }
        jdbc.sql("SELECT id, retail_price FROM product WHERE id IN (:ids)")
                .param("ids", ids)
                .query((rs, rowNum) -> prices.put(rs.getLong("id"), rs.getBigDecimal("retail_price")))
                .list();
        return prices;
    }

    private Product mapProduct(ResultSet rs, int rowNum) throws SQLException {
        return new Product(
                rs.getLong("id"),
                rs.getString("article"),
                rs.getString("name"),
                rs.getString("barcode"),
                rs.getLong("category_id"),
                rs.getLong("brand_id"),
                rs.getLong("unit_id"),
                rs.getBigDecimal("retail_price"));
    }

    private ProductInfo mapInfo(ResultSet rs, int rowNum) throws SQLException {
        return new ProductInfo(
                rs.getLong("id"),
                rs.getString("article"),
                rs.getString("name"),
                rs.getString("barcode"),
                rs.getString("unit_code"),
                rs.getString("category_name"),
                rs.getString("brand_name"),
                rs.getBigDecimal("retail_price"));
    }
}

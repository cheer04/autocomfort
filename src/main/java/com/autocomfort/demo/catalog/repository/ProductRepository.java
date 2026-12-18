package com.autocomfort.demo.catalog.repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.autocomfort.demo.catalog.domain.Product;
import com.autocomfort.demo.catalog.domain.ProductInfo;

public interface ProductRepository {

    Long insert(Product product);

    void update(Product product);

    Optional<Product> findById(Long id);

    Optional<Product> findByArticle(String article);

    Optional<Product> findByBarcode(String barcode);

    /** Товары для показа по набору id; порядок — по артикулу. */
    List<ProductInfo> findInfoByIds(Collection<Long> ids);

    /** Поиск по части артикула, названия или по точному штрихкоду (UC-01). */
    List<ProductInfo> search(String query, int limit);

    /** Товары, подходящие к поколению автомобиля (UC-02). */
    List<ProductInfo> findByGeneration(Long generationId);

    /** Текущие розничные цены — для снимка цены в чеке (П9). */
    Map<Long, BigDecimal> currentPrices(Collection<Long> ids);
}

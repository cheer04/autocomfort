package com.autocomfort.demo.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.autocomfort.demo.catalog.domain.Product;
import com.autocomfort.demo.catalog.domain.ProductInfo;
import com.autocomfort.demo.catalog.repository.ProductRepository;
import com.autocomfort.demo.support.IntegrationTest;
import com.autocomfort.demo.support.TestData;

@IntegrationTest
class JdbcProductRepositoryIT {

    @Autowired
    ProductRepository repository;

    @Autowired
    TestData data;

    @Test
    void insertedProductCanBeFoundById() {
        String article = data.uniqueArticle();
        Product product = new Product(null, article, "Фильтр воздушный", null,
                1L, 1L, data.unitId("шт"), new BigDecimal("650.00"));

        Long id = repository.insert(product);

        Product found = repository.findById(id).orElseThrow();
        assertThat(found.article()).isEqualTo(article);
        assertThat(found.retailPrice()).isEqualByComparingTo("650");
    }

    @Test
    void findByIdOfMissingProductIsEmpty() {
        assertThat(repository.findById(-1L)).isEmpty();
    }

    @Test
    void searchFindsSeedProductByPartOfArticleIgnoringCase() {
        List<ProductInfo> found = repository.search("bkr6", 10);

        assertThat(found).extracting(ProductInfo::article).contains("BKR6E", "BKR6E-SET");
    }

    @Test
    void searchTreatsPercentLiterally() {
        assertThat(repository.search("%", 10)).isEmpty();
    }

    @Test
    void findByBarcode() {
        assertThat(repository.findByBarcode("0087295110232")).map(Product::article).contains("BKR6E");
    }
}

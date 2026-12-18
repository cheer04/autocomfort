package com.autocomfort.demo.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

import com.autocomfort.demo.catalog.service.DuplicateProductException;
import com.autocomfort.demo.catalog.service.ProductCommand;
import com.autocomfort.demo.catalog.service.ProductService;
import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.support.IntegrationTest;
import com.autocomfort.demo.support.TestData;

@IntegrationTest
class ProductServiceIT {

    @Autowired
    ProductService service;

    @Autowired
    TestData data;

    private ProductCommand command(String article, String barcode, String price) {
        return new ProductCommand(article, "Колодки тормозные", barcode, 1L, 1L, data.unitId("шт"),
                new BigDecimal(price), List.of());
    }

    @Test
    @WithMockUser(roles = "STOREKEEPER")
    void storekeeperCreatesProductWithCompatibility() {
        Long id = service.create(new ProductCommand(data.uniqueArticle(), "Колодки", null, 1L, 1L,
                data.unitId("шт"), new BigDecimal("1200"), List.of(1L)));

        assertThat(service.compatibleGenerationIds(id)).containsExactly(1L);
    }

    @Test
    @WithMockUser(roles = "STOREKEEPER")
    void duplicateArticleIsRejected() { // П8
        assertThatThrownBy(() -> service.create(command("BKR6E", null, "100")))
                .isInstanceOf(DuplicateProductException.class)
                .hasMessageContaining("BKR6E");
    }

    @Test
    @WithMockUser(roles = "STOREKEEPER")
    void duplicateBarcodeIsRejected() { // П8
        assertThatThrownBy(() -> service.create(command(data.uniqueArticle(), "0087295110232", "100")))
                .isInstanceOf(DuplicateProductException.class);
    }

    @Test
    @WithMockUser(roles = "STOREKEEPER")
    void priceMustBePositive() {
        assertThatThrownBy(() -> service.create(command(data.uniqueArticle(), null, "0")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @WithMockUser(roles = "SELLER")
    void sellerCannotCreateProducts() { // ADR-013
        assertThatThrownBy(() -> service.create(command(data.uniqueArticle(), null, "100")))
                .isInstanceOf(AccessDeniedException.class);
    }
}

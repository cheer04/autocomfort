package com.autocomfort.demo.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.autocomfort.demo.stock.repository.StockRepository;
import com.autocomfort.demo.support.IntegrationTest;
import com.autocomfort.demo.support.TestData;

/** SQL хранилища остатков на настоящем PostgreSQL. */
@IntegrationTest
class JdbcStockRepositoryIT {

    @Autowired
    StockRepository repository;

    @Autowired
    TestData data;

    @Test
    void addToBalanceCreatesRowThenAdds() {
        Long product = data.newProduct();

        repository.addToBalance(product, new BigDecimal("5"));
        repository.addToBalance(product, new BigDecimal("2.5"));

        assertThat(repository.findBalance(product)).hasValueSatisfying(q -> assertThat(q).isEqualByComparingTo("7.5"));
    }

    @Test
    void decreaseIfEnoughSucceedsWhenEnough() {
        Long product = data.newProduct();
        repository.addToBalance(product, new BigDecimal("10"));

        assertThat(repository.decreaseIfEnough(product, new BigDecimal("10"))).isTrue();
        assertThat(repository.findBalance(product)).hasValueSatisfying(q -> assertThat(q).isEqualByComparingTo("0"));
    }

    @Test
    void decreaseFailsWhenNotEnough() { // П1
        Long product = data.newProduct();
        repository.addToBalance(product, new BigDecimal("7"));

        assertThat(repository.decreaseIfEnough(product, new BigDecimal("8"))).isFalse();
        assertThat(repository.findBalance(product)).hasValueSatisfying(q -> assertThat(q).isEqualByComparingTo("7"));
    }

    @Test
    void decreaseFailsWhenNoBalanceRow() {
        assertThat(repository.decreaseIfEnough(data.newProduct(), BigDecimal.ONE)).isFalse();
    }

    @Test
    void sumMovementsOfProductWithoutMovementsIsZero() {
        assertThat(repository.sumMovements(data.newProduct())).isEqualByComparingTo("0");
    }
}

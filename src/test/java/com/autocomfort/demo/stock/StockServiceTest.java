package com.autocomfort.demo.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.autocomfort.demo.stock.domain.DocumentRef;
import com.autocomfort.demo.stock.domain.MovementType;
import com.autocomfort.demo.stock.domain.StockMovement;
import com.autocomfort.demo.stock.service.InsufficientStockException;
import com.autocomfort.demo.stock.service.StockService;

/** Unit-тест StockService на подделке: без Spring и без базы. */
class StockServiceTest {

    private static final Long PRODUCT = 1L;
    private static final Long USER = 7L;

    private FakeStockRepository repository;
    private StockService service;

    @BeforeEach
    void setUp() {
        repository = new FakeStockRepository();
        service = new StockService(repository);
    }

    @Test
    void increaseAddsToBalanceAndWritesPositiveMovement() {
        service.increase(PRODUCT, new BigDecimal("10"), DocumentRef.receipt(100L), USER);

        assertThat(service.balanceOf(PRODUCT)).isEqualByComparingTo("10");
        StockMovement m = repository.movements.getFirst();
        assertThat(m.quantityChange()).isEqualByComparingTo("10");
        assertThat(m.type()).isEqualTo(MovementType.RECEIPT);
        assertThat(m.document().idFor(MovementType.RECEIPT)).isEqualTo(100L);
        assertThat(m.createdBy()).isEqualTo(USER);
    }

    @Test
    void decreaseWritesNegativeMovement() {
        service.increase(PRODUCT, new BigDecimal("10"), DocumentRef.receipt(100L), USER);

        service.decrease(PRODUCT, new BigDecimal("3"), DocumentRef.writeOff(200L), USER);

        assertThat(service.balanceOf(PRODUCT)).isEqualByComparingTo("7");
        assertThat(repository.movements.getLast().quantityChange()).isEqualByComparingTo("-3");
        assertThat(repository.movements.getLast().type()).isEqualTo(MovementType.WRITE_OFF);
    }

    @Test
    void decreaseFailsWhenNotEnoughAndChangesNothing() {
        service.increase(PRODUCT, new BigDecimal("7"), DocumentRef.receipt(100L), USER);

        assertThatThrownBy(() -> service.decrease(PRODUCT, new BigDecimal("8"), DocumentRef.sale(300L), USER))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("нужно 8")
                .hasMessageContaining("есть 7");

        assertThat(service.balanceOf(PRODUCT)).isEqualByComparingTo("7");
        assertThat(repository.movements).hasSize(1); // движение расхода не записано
    }

    @Test
    void decreaseOfUnknownProductFails() {
        assertThatThrownBy(() -> service.decrease(PRODUCT, BigDecimal.ONE, DocumentRef.sale(300L), USER))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void balanceEqualsSumOfMovements() { // П2
        service.increase(PRODUCT, new BigDecimal("10"), DocumentRef.receipt(1L), USER);
        service.decrease(PRODUCT, new BigDecimal("3"), DocumentRef.sale(2L), USER);
        service.increase(PRODUCT, new BigDecimal("1"), DocumentRef.customerReturn(3L), USER);
        service.decrease(PRODUCT, new BigDecimal("2"), DocumentRef.writeOff(4L), USER);

        assertThat(service.balanceOf(PRODUCT)).isEqualByComparingTo("6");
        assertThat(repository.sumMovements(PRODUCT)).isEqualByComparingTo(service.balanceOf(PRODUCT));
    }

    @Test
    void quantityMustBePositive() { // П10
        assertThatThrownBy(() -> service.increase(PRODUCT, BigDecimal.ZERO, DocumentRef.receipt(1L), USER))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.decrease(PRODUCT, new BigDecimal("-1"), DocumentRef.sale(1L), USER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void balancesOfReturnsZeroForProductsNeverReceived() {
        service.increase(PRODUCT, new BigDecimal("2"), DocumentRef.receipt(1L), USER);

        assertThat(service.balancesOf(List.of(PRODUCT, 99L)))
                .containsEntry(99L, BigDecimal.ZERO)
                .hasSize(2);
    }
}

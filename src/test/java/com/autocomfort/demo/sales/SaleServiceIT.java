package com.autocomfort.demo.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.sales.domain.SaleItem;
import com.autocomfort.demo.sales.service.SaleCommand;
import com.autocomfort.demo.sales.service.SaleCommand.Line;
import com.autocomfort.demo.sales.service.SaleService;
import com.autocomfort.demo.sales.service.ShiftService;
import com.autocomfort.demo.stock.service.InsufficientStockException;
import com.autocomfort.demo.support.IntegrationTest;

@IntegrationTest
@WithMockUser(roles = "SELLER")
class SaleServiceIT extends SalesTestBase {

    @Autowired SaleService saleService;
    @Autowired ShiftService shiftService;

    @Test
    void saleWithoutOpenShiftIsRejected() { // П5
        Long product = productInStock("5", "100");

        assertThatThrownBy(() -> saleService.post(new SaleCommand(list(new Line(product, BigDecimal.ONE))), seller))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("смену");
        assertThat(stockService.balanceOf(product)).isEqualByComparingTo("5");
    }

    @Test
    void saleKeepsPriceSnapshot() { // П9
        Long product = productInStock("5", "450.00");
        shiftService.open(seller);

        Long saleId = saleService.post(new SaleCommand(list(new Line(product, new BigDecimal("2")))), seller);
        setPrice(product, "999.00"); // цена в каталоге поменялась после продажи

        SaleItem item = saleService.items(saleId).getFirst();
        assertThat(item.price()).isEqualByComparingTo("450.00");
        assertThat(saleService.view(saleId).total()).isEqualByComparingTo("900.00");
        assertThat(stockService.balanceOf(product)).isEqualByComparingTo("3");
    }

    @Test
    void sameProductScannedTwiceBecomesOneLine() {
        Long product = productInStock("5", "100");
        shiftService.open(seller);

        Long saleId = saleService.post(new SaleCommand(list(
                new Line(product, BigDecimal.ONE), new Line(product, BigDecimal.ONE))), seller);

        assertThat(saleService.items(saleId)).hasSize(1)
                .first().satisfies(i -> assertThat(i.quantity()).isEqualByComparingTo("2"));
    }

    @Test
    void notEnoughStockRollsBackTheWholeSale() { // П1, П3
        Long plenty = productInStock("10", "100");
        Long scarce = productInStock("1", "100");
        shiftService.open(seller);
        int salesBefore = data.count("sale");

        assertThatThrownBy(() -> saleService.post(new SaleCommand(list(
                new Line(plenty, BigDecimal.ONE), new Line(scarce, new BigDecimal("2")))), seller))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(data.count("sale")).isEqualTo(salesBefore);
        assertThat(stockService.balanceOf(plenty)).isEqualByComparingTo("10");
    }
}

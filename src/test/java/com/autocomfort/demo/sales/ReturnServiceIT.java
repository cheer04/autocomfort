package com.autocomfort.demo.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.sales.service.ReturnCommand;
import com.autocomfort.demo.sales.service.ReturnService;
import com.autocomfort.demo.sales.service.SaleCommand;
import com.autocomfort.demo.sales.service.SaleService;
import com.autocomfort.demo.sales.service.ShiftService;
import com.autocomfort.demo.support.IntegrationTest;

@IntegrationTest
@WithMockUser(roles = "SELLER")
class ReturnServiceIT extends SalesTestBase {

    @Autowired SaleService saleService;
    @Autowired ReturnService returnService;
    @Autowired ShiftService shiftService;

    private Long sell(Long product, String quantity) {
        return saleService.post(new SaleCommand(list(new SaleCommand.Line(product, new BigDecimal(quantity)))), seller);
    }

    private ReturnCommand returnOf(Long saleId, Long product, String quantity) {
        return new ReturnCommand(saleId, "Не подошло", list(new ReturnCommand.Line(product, new BigDecimal(quantity))));
    }

    @Test
    void cannotReturnMoreThanSold() { // П7
        Long product = productInStock("10", "100");
        shiftService.open(seller);
        Long saleId = sell(product, "3");

        assertThatThrownBy(() -> returnService.post(returnOf(saleId, product, "4"), seller))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не больше 3");
    }

    @Test
    void earlierReturnsAreTakenIntoAccount() { // П7
        Long product = productInStock("10", "100");
        shiftService.open(seller);
        Long saleId = sell(product, "3");

        returnService.post(returnOf(saleId, product, "2"), seller);

        assertThatThrownBy(() -> returnService.post(returnOf(saleId, product, "2"), seller))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не больше 1");
        returnService.post(returnOf(saleId, product, "1"), seller);
        assertThat(returnService.returnable(saleId).getFirst().available()).isEqualByComparingTo("0");
        assertThat(stockService.balanceOf(product)).isEqualByComparingTo("10");
    }

    @Test
    void reasonIsRequired() {
        Long product = productInStock("10", "100");
        shiftService.open(seller);
        Long saleId = sell(product, "1");

        assertThatThrownBy(() -> returnService.post(
                new ReturnCommand(saleId, "  ", list(new ReturnCommand.Line(product, BigDecimal.ONE))), seller))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void productNotInSaleIsRejected() {
        Long product = productInStock("10", "100");
        Long other = productInStock("10", "100");
        shiftService.open(seller);
        Long saleId = sell(product, "1");

        assertThatThrownBy(() -> returnService.post(returnOf(saleId, other, "1"), seller))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("нет в чеке");
    }
}

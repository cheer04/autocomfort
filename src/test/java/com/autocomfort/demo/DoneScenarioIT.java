package com.autocomfort.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;

import com.autocomfort.demo.sales.service.ReturnCommand;
import com.autocomfort.demo.sales.service.ReturnService;
import com.autocomfort.demo.sales.service.SaleCommand;
import com.autocomfort.demo.sales.service.SaleService;
import com.autocomfort.demo.sales.service.ShiftService;
import com.autocomfort.demo.stock.domain.MovementRow;
import com.autocomfort.demo.stock.domain.MovementType;
import com.autocomfort.demo.stock.domain.WriteOffReason;
import com.autocomfort.demo.stock.service.ReceiptCommand;
import com.autocomfort.demo.stock.service.ReceiptService;
import com.autocomfort.demo.stock.service.StockReportService;
import com.autocomfort.demo.stock.service.StockService;
import com.autocomfort.demo.stock.service.WriteOffCommand;
import com.autocomfort.demo.stock.service.WriteOffService;
import com.autocomfort.demo.support.IntegrationTest;
import com.autocomfort.demo.support.TestData;

/**
 * «Критерий готовности v1» одним тестом — весь путь товара:
 * приёмка 10 → продажа 3 → возврат 1 → списание 2 → остаток 6,
 * в журнале 4 движения, отчёт на сегодня показывает 6.
 * <p>
 * Роль меняется по ходу сценария, поэтому @WithMockUser стоит на всём классе
 * со всеми тремя ролями: здесь проверяем учёт, а права — в AccessRulesIT.
 */
@IntegrationTest
@WithMockUser(roles = {"STOREKEEPER", "SELLER", "MANAGER"})
class DoneScenarioIT {

    @Autowired ReceiptService receiptService;
    @Autowired WriteOffService writeOffService;
    @Autowired ShiftService shiftService;
    @Autowired SaleService saleService;
    @Autowired ReturnService returnService;
    @Autowired StockService stockService;
    @Autowired StockReportService reportService;
    @Autowired TestData data;

    @Test
    void fullPathOfAProduct() {
        Long storekeeper = data.userId("storekeeper");
        Long seller = data.userId("seller");
        data.closeShiftOf("seller");
        Long product = data.newProduct(new BigDecimal("250.00"));

        receiptService.post(new ReceiptCommand(data.supplierId(),
                List.of(new ReceiptCommand.Line(product, new BigDecimal("10"), new BigDecimal("150.00")))), storekeeper);

        shiftService.open(seller);
        Long saleId = saleService.post(new SaleCommand(
                List.of(new SaleCommand.Line(product, new BigDecimal("3")))), seller);
        returnService.post(new ReturnCommand(saleId, "Не подошла",
                List.of(new ReturnCommand.Line(product, BigDecimal.ONE))), seller);
        shiftService.close(seller);

        writeOffService.post(new WriteOffCommand(WriteOffReason.DEFECT,
                List.of(new WriteOffCommand.Line(product, new BigDecimal("2")))), storekeeper);

        assertThat(stockService.balanceOf(product)).isEqualByComparingTo("6");

        List<MovementRow> movements = reportService.movements(product);
        assertThat(movements).hasSize(4);
        assertThat(movements).extracting(MovementRow::type).containsExactlyInAnyOrder(
                MovementType.RECEIPT, MovementType.SALE, MovementType.CUSTOMER_RETURN, MovementType.WRITE_OFF);
        assertThat(movements.getFirst().balanceAfter()).isEqualByComparingTo("6"); // самое новое — первым

        var row = reportService.balancesOn(LocalDate.now()).rows().stream()
                .filter(r -> r.productId().equals(product)).findFirst().orElseThrow();
        assertThat(row.quantity()).isEqualByComparingTo("6");
        assertThat(row.retailValue()).isEqualByComparingTo("1500.00");

        // Вчера этого товара ещё не было.
        assertThat(reportService.balancesOn(LocalDate.now().minusDays(1)).rows())
                .noneMatch(r -> r.productId().equals(product));
    }
}

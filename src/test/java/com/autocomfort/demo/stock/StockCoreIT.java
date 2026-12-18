package com.autocomfort.demo.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;

import com.autocomfort.demo.stock.domain.WriteOffReason;
import com.autocomfort.demo.stock.repository.StockRepository;
import com.autocomfort.demo.stock.service.InsufficientStockException;
import com.autocomfort.demo.stock.service.ReceiptCommand;
import com.autocomfort.demo.stock.service.ReceiptService;
import com.autocomfort.demo.stock.service.StockService;
import com.autocomfort.demo.stock.service.WriteOffCommand;
import com.autocomfort.demo.stock.service.WriteOffService;
import com.autocomfort.demo.support.IntegrationTest;
import com.autocomfort.demo.support.TestData;

/**
 * Ключевой тест ядра (этап 1): приёмка 10 → списание 3 → остаток 7;
 * списание 8 отклоняется, и от него не остаётся НИЧЕГО (П1, П2, П3).
 * <p>
 * Тест специально без {@code @Transactional}: иначе всё шло бы в одной
 * тестовой транзакции, и откат внутри сервиса нельзя было бы проверить.
 */
@IntegrationTest
@WithMockUser(roles = "STOREKEEPER")
class StockCoreIT {

    @Autowired ReceiptService receiptService;
    @Autowired WriteOffService writeOffService;
    @Autowired StockService stockService;
    @Autowired StockRepository stockRepository;
    @Autowired TestData data;

    @Test
    void receiptThenWriteOffThenRejectedWriteOff() {
        Long user = data.userId("storekeeper");
        Long product = data.newProduct();

        receiptService.post(new ReceiptCommand(data.supplierId(),
                List.of(new ReceiptCommand.Line(product, new BigDecimal("10"), new BigDecimal("50.00")))), user);
        writeOffService.post(new WriteOffCommand(WriteOffReason.DEFECT,
                List.of(new WriteOffCommand.Line(product, new BigDecimal("3")))), user);

        assertThat(stockService.balanceOf(product)).isEqualByComparingTo("7");
        assertThat(stockRepository.sumMovements(product)).isEqualByComparingTo("7"); // П2

        int writeOffsBefore = data.count("write_off");
        assertThatThrownBy(() -> writeOffService.post(new WriteOffCommand(WriteOffReason.LOSS,
                List.of(new WriteOffCommand.Line(product, new BigDecimal("8")))), user))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Тестовый товар");

        assertThat(stockService.balanceOf(product)).isEqualByComparingTo("7");
        assertThat(stockRepository.sumMovements(product)).isEqualByComparingTo("7");
        assertThat(data.count("write_off")).isEqualTo(writeOffsBefore); // шапка документа тоже откатилась
    }

    @Test
    void oneBadLineRollsBackTheWholeDocument() { // П3
        Long user = data.userId("storekeeper");
        Long plenty = data.newProduct();
        Long scarce = data.newProduct();
        receiptService.post(new ReceiptCommand(data.supplierId(), List.of(
                new ReceiptCommand.Line(plenty, new BigDecimal("10"), BigDecimal.ONE),
                new ReceiptCommand.Line(scarce, new BigDecimal("1"), BigDecimal.ONE))), user);

        assertThatThrownBy(() -> writeOffService.post(new WriteOffCommand(WriteOffReason.DEFECT, List.of(
                new WriteOffCommand.Line(plenty, new BigDecimal("5")),
                new WriteOffCommand.Line(scarce, new BigDecimal("2")))), user))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(stockService.balanceOf(plenty)).isEqualByComparingTo("10"); // первая строка тоже не списана
        assertThat(stockService.balanceOf(scarce)).isEqualByComparingTo("1");
    }

    @Test
    @WithMockUser(roles = "SELLER")
    void sellerCannotPostReceipt() {
        assertThatThrownBy(() -> receiptService.post(new ReceiptCommand(data.supplierId(),
                List.of(new ReceiptCommand.Line(data.newProduct(), BigDecimal.ONE, BigDecimal.ONE))),
                data.userId("seller")))
                .isInstanceOf(AccessDeniedException.class);
    }
}

package com.autocomfort.demo.stock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.stock.domain.WriteOffReason;
import com.autocomfort.demo.stock.service.WriteOffCommand;
import com.autocomfort.demo.stock.service.WriteOffCommand.Line;
import com.autocomfort.demo.stock.service.WriteOffService;

/**
 * Проверки входных данных списания. Они срабатывают до любого обращения
 * к базе, поэтому вместо хранилищ можно передать null.
 */
class WriteOffServiceTest {

    private final WriteOffService service = new WriteOffService(null, null, null, null);

    @Test
    void reasonIsRequired() {
        assertThatThrownBy(() -> service.post(new WriteOffCommand(null, List.of(new Line(1L, BigDecimal.ONE))), 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("причину");
    }

    @Test
    void atLeastOneLine() {
        assertThatThrownBy(() -> service.post(new WriteOffCommand(WriteOffReason.DEFECT, List.of()), 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("хотя бы одну строку");
    }

    @Test
    void quantityMustBePositive() { // П10
        assertThatThrownBy(() -> service.post(
                new WriteOffCommand(WriteOffReason.DEFECT, List.of(new Line(1L, BigDecimal.ZERO))), 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("больше нуля");
    }

    @Test
    void sameProductTwiceIsRejected() {
        assertThatThrownBy(() -> service.post(new WriteOffCommand(WriteOffReason.LOSS, List.of(
                new Line(1L, BigDecimal.ONE), new Line(1L, BigDecimal.TEN))), 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Строка 2");
    }
}

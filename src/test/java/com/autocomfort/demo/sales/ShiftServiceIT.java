package com.autocomfort.demo.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.sales.service.ShiftService;
import com.autocomfort.demo.support.IntegrationTest;

@IntegrationTest
@WithMockUser(roles = "SELLER")
class ShiftServiceIT extends SalesTestBase {

    @Autowired
    ShiftService shiftService;

    @Test
    void secondOpenShiftIsRejected() { // П6
        shiftService.open(seller);

        assertThatThrownBy(() -> shiftService.open(seller))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Смена уже открыта");
    }

    @Test
    void closeThenOpenAgain() {
        Long first = shiftService.open(seller);
        shiftService.close(seller);

        assertThat(shiftService.currentOpen(seller)).isEmpty();
        Long second = shiftService.open(seller);
        assertThat(second).isNotEqualTo(first);
    }

    @Test
    void closeWithoutOpenShiftIsRejected() {
        assertThatThrownBy(() -> shiftService.close(seller))
                .isInstanceOf(BusinessRuleException.class);
    }
}

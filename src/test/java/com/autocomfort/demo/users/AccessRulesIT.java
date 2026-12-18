package com.autocomfort.demo.users;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import com.autocomfort.demo.support.IntegrationTest;
import com.autocomfort.demo.users.domain.Role;
import com.autocomfort.demo.users.security.AppUserDetails;

/**
 * Вход и права через HTTP — так, как их увидит браузер.
 * Пароли seed-пользователей совпадают с логинами (V2); тест входа заодно
 * проверяет, что BCrypt-хеши в миграции верные.
 */
@IntegrationTest
@AutoConfigureMockMvc
class AccessRulesIT {

    @Autowired
    MockMvc mvc;

    private static AppUserDetails as(Long id, Role role) {
        return new AppUserDetails(id, role.name().toLowerCase(), "", "Тест", role);
    }

    @ParameterizedTest
    @CsvSource({"storekeeper", "seller", "manager"})
    void seedUsersCanLogIn(String login) throws Exception {
        mvc.perform(formLogin("/login").user(login).password(login))
                .andExpect(authenticated().withUsername(login))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(formLogin("/login").user("seller").password("nope"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void anonymousIsSentToLogin() throws Exception {
        mvc.perform(get("/catalog"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void homeRedirectsByRole() throws Exception {
        mvc.perform(get("/").with(user(as(1L, Role.STOREKEEPER)))).andExpect(redirectedUrl("/catalog"));
        mvc.perform(get("/").with(user(as(2L, Role.SELLER)))).andExpect(redirectedUrl("/sales/checkout"));
        mvc.perform(get("/").with(user(as(3L, Role.MANAGER)))).andExpect(redirectedUrl("/stock/report"));
    }

    @Test
    void sellerCannotOpenReceiptForm() throws Exception {
        mvc.perform(get("/stock/receipts/new").with(user(as(2L, Role.SELLER))))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/403"));
    }

    @Test
    void sellerCannotPostReceiptEvenBypassingTheForm() throws Exception { // ADR-013: защита в сервисе
        mvc.perform(post("/stock/receipts/new").with(user(as(2L, Role.SELLER))).with(csrf())
                        .param("supplierId", "1")
                        .param("lines[0].productId", "1")
                        .param("lines[0].quantity", "1")
                        .param("lines[0].price", "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerSeesStockReport() throws Exception {
        mvc.perform(get("/stock/report").with(user(as(3L, Role.MANAGER))))
                .andExpect(status().isOk());
    }

    @Test
    void storekeeperCannotSeeCheckout() throws Exception {
        mvc.perform(get("/sales/checkout").with(user(as(1L, Role.STOREKEEPER))))
                .andExpect(status().isForbidden());
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/sales/shift/open").with(user(as(2L, Role.SELLER))))
                .andExpect(status().isForbidden());
    }

    @Test
    void productSearchApiReturnsJson() throws Exception {
        mvc.perform(get("/api/products").param("q", "BKR6E").with(user(as(2L, Role.SELLER))))
                .andExpect(status().isOk());
    }
}

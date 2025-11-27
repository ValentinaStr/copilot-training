package com.example.currency.api;

import com.example.currency.AbstractIntegrationTest;
import com.example.currency.domain.Currency;
import com.example.currency.repository.CurrencyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test using Testcontainers with real PostgreSQL database.
 * Extends {@link AbstractIntegrationTest} to inherit PostgreSQL container setup.
 */
@AutoConfigureMockMvc
class CurrencyControllerIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    CurrencyRepository currencyRepository;

    @BeforeEach
    @Transactional
    void seed() {
        if (!currencyRepository.existsById("USD")) {
            Currency usd = new Currency();
            usd.setCode("USD");
            usd.setEnabled(true);
            currencyRepository.save(usd);
        }
        if (!currencyRepository.existsById("EUR")) {
            Currency eur = new Currency();
            eur.setCode("EUR");
            eur.setEnabled(true);
            currencyRepository.save(eur);
        }
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    void createCurrency201() throws Exception {
        mockMvc.perform(post("/api/v1/currencies")
                .contentType("application/json")
                .content("{\"code\":\"GBP\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("GBP"));
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    void createCurrencyConflict409() throws Exception {
        // USD seeded by liquibase
        mockMvc.perform(post("/api/v1/currencies")
                .contentType("application/json")
                .content("{\"code\":\"USD\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void createCurrencyForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/currencies")
                .contentType("application/json")
                .content("{\"code\":\"CAD\"}"))
                .andExpect(status().isForbidden());
    }
}

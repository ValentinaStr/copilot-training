package com.example.currency.api;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.example.currency.repository.CurrencyRepository;
import com.example.currency.domain.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CurrencyControllerIntegrationTest {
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

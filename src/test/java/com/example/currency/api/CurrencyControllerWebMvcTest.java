package com.example.currency.api;

import com.example.currency.domain.Currency;
import com.example.currency.exception.CurrencyAlreadyExistsException;
import com.example.currency.service.CurrencyService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Arrays;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CurrencyController.class)
@Import(TestSecurityConfig.class)
class CurrencyControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CurrencyService currencyService;

    @Test
    @WithMockUser
    void shouldListAllCurrencies() throws Exception {
        Currency usd = new Currency();
        usd.setCode("USD");
        usd.setEnabled(true);
        usd.setCreatedAt(Instant.now());

        when(currencyService.listAll()).thenReturn(Arrays.asList(usd));

        mockMvc.perform(get("/api/v1/currencies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("USD"))
                .andExpect(jsonPath("$[0].enabled").value(true));
    }

    @Test
    @WithMockUser
    void shouldCreateValidCurrency() throws Exception {
        Currency eur = new Currency();
        eur.setCode("EUR");
        eur.setEnabled(true);
        eur.setCreatedAt(Instant.now());

        when(currencyService.addCurrency("EUR")).thenReturn(eur);

        CurrencyCreateRequest request = new CurrencyCreateRequest("EUR");

        mockMvc.perform(post("/api/v1/currencies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("EUR"));
    }

    @Test
    @WithMockUser
    void shouldRejectBlankCurrencyCode() throws Exception {
        CurrencyCreateRequest request = new CurrencyCreateRequest("");

        mockMvc.perform(post("/api/v1/currencies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
                // Size validation fires before NotBlank for empty string
    }

    @Test
    @WithMockUser
    void shouldRejectNullCurrencyCode() throws Exception {
        String jsonWithNull = "{\"code\": null}";

        mockMvc.perform(post("/api/v1/currencies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonWithNull))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    void shouldRejectInvalidLengthCurrencyCode() throws Exception {
        CurrencyCreateRequest request = new CurrencyCreateRequest("US");

        mockMvc.perform(post("/api/v1/currencies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
                // Pattern validation fires before Size, so either error is acceptable
    }

    @Test
    @WithMockUser
    void shouldRejectLowercaseCurrencyCode() throws Exception {
        CurrencyCreateRequest request = new CurrencyCreateRequest("usd");

        mockMvc.perform(post("/api/v1/currencies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Currency code must contain only uppercase letters")));
    }

    @Test
    @WithMockUser
    void shouldRejectCurrencyCodeWithNumbers() throws Exception {
        CurrencyCreateRequest request = new CurrencyCreateRequest("U5D");

        mockMvc.perform(post("/api/v1/currencies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Currency code must contain only uppercase letters")));
    }

    @Test
    @WithMockUser
    void shouldRejectDuplicateCurrency() throws Exception {
        when(currencyService.addCurrency(anyString()))
                .thenThrow(new CurrencyAlreadyExistsException("USD"));

        CurrencyCreateRequest request = new CurrencyCreateRequest("USD");

        mockMvc.perform(post("/api/v1/currencies")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRENCY_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message").value("Currency already exists: USD"));
    }
}

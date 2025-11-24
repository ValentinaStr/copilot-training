package com.example.currency.api.rates;

import com.example.currency.domain.Currency;
import com.example.currency.domain.ExchangeRate;
import com.example.currency.exception.RateNotFoundException;
import com.example.currency.provider.ProviderAggregationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExchangeRateController.class)
class ExchangeRateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProviderAggregationService aggregationService;

    @Test
    @WithMockUser
    void shouldConvertAmount() throws Exception {
        // Given
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("USD");
        rate.setTargetCurrency("EUR");
        rate.setRate(new BigDecimal("0.85"));
        rate.setCollectedAt(Instant.now());

        when(aggregationService.getLatest(eq("USD"), eq("EUR"))).thenReturn(rate);

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/exchange-rates")
                .param("amount", "100")
                .param("from", "USD")
                .param("to", "EUR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base").value("USD"))
                .andExpect(jsonPath("$.target").value("EUR"))
                .andExpect(jsonPath("$.amount").value(100))
                .andExpect(jsonPath("$.rate").value(0.85))
                .andExpect(jsonPath("$.converted").value(85.00));
    }

    @Test
    @WithMockUser
    void shouldReturnNotFoundWhenRateNotAvailable() throws Exception {
        // Given
        when(aggregationService.getLatest(eq("USD"), eq("XYZ")))
                .thenThrow(new RateNotFoundException("USD", "XYZ"));

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/exchange-rates")
                .param("amount", "100")
                .param("from", "USD")
                .param("to", "XYZ"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RATE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Exchange rate not found for USD -> XYZ"));
    }

    @Test
    @WithMockUser
    void shouldHandleDecimalAmounts() throws Exception {
        // Given
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("GBP");
        rate.setTargetCurrency("JPY");
        rate.setRate(new BigDecimal("188.50"));
        rate.setCollectedAt(Instant.now());

        when(aggregationService.getLatest(eq("GBP"), eq("JPY"))).thenReturn(rate);

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/exchange-rates")
                .param("amount", "50.75")
                .param("from", "GBP")
                .param("to", "JPY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base").value("GBP"))
                .andExpect(jsonPath("$.target").value("JPY"))
                .andExpect(jsonPath("$.amount").value(50.75))
                .andExpect(jsonPath("$.rate").value(188.50))
                .andExpect(jsonPath("$.converted").value(9566.375));
    }

    @Test
    @WithMockUser
    void shouldConvertSmallAmounts() throws Exception {
        // Given
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("BTC");
        rate.setTargetCurrency("USD");
        rate.setRate(new BigDecimal("45000.00"));
        rate.setCollectedAt(Instant.now());

        when(aggregationService.getLatest(eq("BTC"), eq("USD"))).thenReturn(rate);

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/exchange-rates")
                .param("amount", "0.001")
                .param("from", "BTC")
                .param("to", "USD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.converted").value(45.000));
    }

    @Test
    @WithMockUser
    void shouldHandleZeroAmount() throws Exception {
        // Given
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("EUR");
        rate.setTargetCurrency("USD");
        rate.setRate(new BigDecimal("1.10"));
        rate.setCollectedAt(Instant.now());

        when(aggregationService.getLatest(eq("EUR"), eq("USD"))).thenReturn(rate);

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/exchange-rates")
                .param("amount", "0")
                .param("from", "EUR")
                .param("to", "USD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.converted").value(0));
    }
}

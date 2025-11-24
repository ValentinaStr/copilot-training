package com.example.currency.api;

import com.example.currency.domain.ExchangeRate;
import com.example.currency.repository.ExchangeRateRepository;
import com.example.currency.security.SecurityConfig;
import com.example.currency.security.UserRepository;
import com.example.currency.trend.PeriodParser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrendController.class)
@Import({SecurityConfig.class, UserRepository.class})
@TestPropertySource(properties = {"rates.trend.allowed-periods=1H,12H,1D,7D,30D"})
class TrendControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ExchangeRateRepository exchangeRateRepository;

    @MockBean
    private PeriodParser periodParser;

    @MockBean
    private UserRepository userRepository;

    @Test
    @WithMockUser(roles = "PREMIUM_USER")
    void shouldCalculateTrend() throws Exception {
        // Given
        ExchangeRate first = new ExchangeRate();
        first.setBaseCurrency("USD");
        first.setTargetCurrency("EUR");
        first.setRate(new BigDecimal("1.00"));
        first.setCollectedAt(Instant.now().minusSeconds(3600));

        ExchangeRate last = new ExchangeRate();
        last.setBaseCurrency("USD");
        last.setTargetCurrency("EUR");
        last.setRate(new BigDecimal("1.10"));
        last.setCollectedAt(Instant.now());

        when(exchangeRateRepository.findByBaseCurrencyAndTargetCurrencyAndCollectedAtBetweenOrderByCollectedAtAsc(
                eq("USD"), eq("EUR"), any(Instant.class), any(Instant.class)))
                .thenReturn(Arrays.asList(first, last));

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/trends")
                .param("from", "USD")
                .param("to", "EUR")
                .param("period", "1H"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base").value("USD"))
                .andExpect(jsonPath("$.target").value("EUR"))
                .andExpect(jsonPath("$.period").value("1H"))
                .andExpect(jsonPath("$.startRate").value(1.00))
                .andExpect(jsonPath("$.endRate").value(1.10))
                .andExpect(jsonPath("$.percentChange").value(10.0000));
    }

    @Test
    @WithMockUser(roles = "PREMIUM_USER")
    void shouldReturnNotFoundWhenNoData() throws Exception {
        // Given
        when(exchangeRateRepository.findByBaseCurrencyAndTargetCurrencyAndCollectedAtBetweenOrderByCollectedAtAsc(
                eq("USD"), eq("XYZ"), any(Instant.class), any(Instant.class)))
                .thenReturn(Collections.emptyList());

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/trends")
                .param("from", "USD")
                .param("to", "XYZ")
                .param("period", "1D"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "PREMIUM_USER")
    void shouldReturnBadRequestForInvalidPeriod() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/currencies/trends")
                .param("from", "USD")
                .param("to", "EUR")
                .param("period", "99Y"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
    }

    @Test
    @WithMockUser(roles = "PREMIUM_USER")
    void shouldHandleNegativeTrend() throws Exception {
        // Given
        ExchangeRate first = new ExchangeRate();
        first.setBaseCurrency("GBP");
        first.setTargetCurrency("USD");
        first.setRate(new BigDecimal("1.30"));
        first.setCollectedAt(Instant.now().minusSeconds(86400));

        ExchangeRate last = new ExchangeRate();
        last.setBaseCurrency("GBP");
        last.setTargetCurrency("USD");
        last.setRate(new BigDecimal("1.25"));
        last.setCollectedAt(Instant.now());

        when(exchangeRateRepository.findByBaseCurrencyAndTargetCurrencyAndCollectedAtBetweenOrderByCollectedAtAsc(
                eq("GBP"), eq("USD"), any(Instant.class), any(Instant.class)))
                .thenReturn(Arrays.asList(first, last));

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/trends")
                .param("from", "GBP")
                .param("to", "USD")
                .param("period", "1D"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentChange").value(-3.8462));
    }

    @Test
    @WithMockUser(roles = "PREMIUM_USER")
    void shouldHandleMultipleDataPoints() throws Exception {
        // Given
        ExchangeRate first = new ExchangeRate();
        first.setRate(new BigDecimal("1.00"));
        first.setCollectedAt(Instant.now().minusSeconds(7200));

        ExchangeRate middle = new ExchangeRate();
        middle.setRate(new BigDecimal("1.05"));
        middle.setCollectedAt(Instant.now().minusSeconds(3600));

        ExchangeRate last = new ExchangeRate();
        last.setRate(new BigDecimal("1.08"));
        last.setCollectedAt(Instant.now());

        when(exchangeRateRepository.findByBaseCurrencyAndTargetCurrencyAndCollectedAtBetweenOrderByCollectedAtAsc(
                eq("EUR"), eq("JPY"), any(Instant.class), any(Instant.class)))
                .thenReturn(Arrays.asList(first, middle, last));

        // When & Then
        mockMvc.perform(get("/api/v1/currencies/trends")
                .param("from", "EUR")
                .param("to", "JPY")
                .param("period", "12H"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startRate").value(1.00))
                .andExpect(jsonPath("$.endRate").value(1.08))
                .andExpect(jsonPath("$.percentChange").value(8.0000));
    }

    @Test
    @WithMockUser(roles = "USER")
    void userCannotAccessTrends() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/currencies/trends")
                .param("from", "USD")
                .param("to", "EUR")
                .param("period", "1D"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedCannotAccessTrends() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/currencies/trends")
                .param("from", "USD")
                .param("to", "EUR")
                .param("period", "1D"))
                .andExpect(status().isUnauthorized());
    }
}

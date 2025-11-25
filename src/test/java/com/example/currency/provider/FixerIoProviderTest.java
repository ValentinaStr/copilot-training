package com.example.currency.provider;

import com.example.currency.domain.ExchangeRate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class FixerIoProviderTest {

    private FixerIoProvider provider;

    @BeforeEach
    void setUp() {
        provider = new FixerIoProvider(WebClient.builder(), "https://api.fixer.io", "test-api-key");
    }

    @Test
    void testGetName() {
        assertThat(provider.getName()).isEqualTo("fixer-io");
    }

    @Test
    void testFetchRatesWithEmptyList() {
        List<ExchangeRate> rates = provider.fetchRates(List.of());
        assertThat(rates).isEmpty();
    }

    @Test
    void testFetchRatesWithSingleCurrency() {
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD"));
        assertThat(rates).isEmpty();
    }

    @Test
    void testFetchRatesFallback() {
        Exception testException = new RuntimeException("Test error");
        List<ExchangeRate> rates = provider.fetchRatesFallback(List.of("USD", "EUR"), testException);
        assertThat(rates).isEmpty();
    }

    @Test
    void testProviderConfiguration() {
        FixerIoProvider customProvider = new FixerIoProvider(WebClient.builder(), "https://custom.api.com", "custom-key");
        assertThat(customProvider.getName()).isEqualTo("fixer-io");
    }

    @Test
    void testFetchRatesReturnsEmptyOnInvalidResponse() {
        // This test verifies that the provider handles API errors gracefully
        // In real scenario with WireMock, we would stub the HTTP call
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));
        
        // With invalid API key or network issues, should return empty list (not throw exception)
        assertThat(rates).isNotNull();
    }

    @Test
    void testMultipleCurrenciesInRequest() {
        // Test that provider can handle multiple target currencies
        List<String> currencies = List.of("USD", "EUR", "GBP", "JPY");
        List<ExchangeRate> rates = provider.fetchRates(currencies);
        
        // Should not throw exception even with invalid API setup
        assertThat(rates).isNotNull();
    }

    @Test
    void testRateProviderInterface() {
        // Verify that FixerIoProvider implements RateProvider correctly
        assertThat(provider).isInstanceOf(RateProvider.class);
        assertThat(provider.getName()).isNotBlank();
    }
}

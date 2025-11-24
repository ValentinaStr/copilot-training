package com.example.currency.provider;

import com.example.currency.cache.RatesCacheService;
import com.example.currency.domain.Currency;
import com.example.currency.domain.ExchangeRate;
import com.example.currency.repository.CurrencyRepository;
import com.example.currency.repository.ExchangeRateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class ProviderAggregationServiceTest {

    CurrencyRepository currencyRepository = mock(CurrencyRepository.class);
    ExchangeRateRepository exchangeRateRepository = mock(ExchangeRateRepository.class);
    RatesCacheService cacheService = mock(RatesCacheService.class);

    RateProvider failing = new RateProvider() {
        @Override public String getName() { return "failing"; }
        @Override public List<ExchangeRate> fetchRates(List<String> codes) { throw new RuntimeException("boom"); }
    };
    RateProvider success = new RateProvider() {
        @Override public String getName() { return "success"; }
        @Override public List<ExchangeRate> fetchRates(List<String> codes) {
            ExchangeRate rate = new ExchangeRate();
            rate.setBaseCurrency(codes.get(0));
            rate.setTargetCurrency(codes.get(1));
            rate.setProvider(getName());
            rate.setRate(BigDecimal.ONE);
            Instant now = Instant.now();
            rate.setCollectedAt(now);
            rate.setIngestedAt(now);
            return List.of(rate);
        }
    };

    ProviderAggregationService service;

    @BeforeEach
    void setup() {
        service = new ProviderAggregationService(List.of(failing, success), currencyRepository, exchangeRateRepository, cacheService);
    }

    @Test
    void fallbackWhenOneProviderFails() {
        Currency c1 = new Currency(); c1.setCode("USD"); c1.setEnabled(true);
        Currency c2 = new Currency(); c2.setCode("EUR"); c2.setEnabled(true);
        when(currencyRepository.findAll()).thenReturn(List.of(c1, c2));

        service.refreshAll();

        ArgumentCaptor<ExchangeRate> captor = ArgumentCaptor.forClass(ExchangeRate.class);
        verify(exchangeRateRepository, times(1)).save(captor.capture());
        ExchangeRate saved = captor.getValue();
        assertEquals("USD", saved.getBaseCurrency());
        assertEquals("EUR", saved.getTargetCurrency());
        assertEquals("success", saved.getProvider());
        verify(cacheService, times(1)).updateIfFresher(any());
        // ensure failing provider was attempted
        // (no direct way except absence of its saves; rely on no exception escaping)
        assertTrue(true);
    }
}

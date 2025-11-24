package com.example.currency.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeRateTest {

    @Test
    void shouldCreateExchangeRateWithAllFields() {
        Instant now = Instant.now();
        
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("USD");
        rate.setTargetCurrency("EUR");
        rate.setRate(BigDecimal.valueOf(1.1));
        rate.setCollectedAt(now);

        assertEquals("USD", rate.getBaseCurrency());
        assertEquals("EUR", rate.getTargetCurrency());
        assertEquals(BigDecimal.valueOf(1.1), rate.getRate());
        assertEquals(now, rate.getCollectedAt());
    }

    @Test
    void shouldImplementEqualsAndHashCode() {
        Instant now = Instant.now();
        
        ExchangeRate rate1 = new ExchangeRate();
        rate1.setId(1L);
        rate1.setBaseCurrency("USD");
        rate1.setTargetCurrency("EUR");
        rate1.setRate(BigDecimal.valueOf(1.1));
        rate1.setCollectedAt(now);
        
        ExchangeRate rate2 = new ExchangeRate();
        rate2.setId(1L);
        rate2.setBaseCurrency("USD");
        rate2.setTargetCurrency("EUR");
        rate2.setRate(BigDecimal.valueOf(1.1));
        rate2.setCollectedAt(now);
        
        ExchangeRate rate3 = new ExchangeRate();
        rate3.setId(2L);
        rate3.setBaseCurrency("USD");
        rate3.setTargetCurrency("GBP");
        rate3.setRate(BigDecimal.valueOf(0.85));
        rate3.setCollectedAt(now);

        assertEquals(rate1, rate2);
        assertEquals(rate1.hashCode(), rate2.hashCode());
        assertNotEquals(rate1, rate3);
    }

    @Test
    void shouldUseSettersCorrectly() {
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("USD");
        rate.setTargetCurrency("JPY");
        rate.setRate(BigDecimal.valueOf(110.5));
        Instant now = Instant.now();
        rate.setCollectedAt(now);

        assertEquals("USD", rate.getBaseCurrency());
        assertEquals("JPY", rate.getTargetCurrency());
        assertEquals(BigDecimal.valueOf(110.5), rate.getRate());
        assertEquals(now, rate.getCollectedAt());
    }

    @Test
    void shouldHandleNullRate() {
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("USD");
        rate.setTargetCurrency("EUR");
        rate.setRate(null);
        rate.setCollectedAt(Instant.now());
        
        assertNull(rate.getRate());
    }

    @Test
    void shouldGenerateToString() {
        Instant now = Instant.now();
        
        ExchangeRate rate = new ExchangeRate();
        rate.setBaseCurrency("USD");
        rate.setTargetCurrency("EUR");
        rate.setRate(BigDecimal.valueOf(1.2));
        rate.setCollectedAt(now);
        
        String toString = rate.toString();

        assertTrue(toString.contains("USD"));
        assertTrue(toString.contains("EUR"));
        assertTrue(toString.contains("1.2"));
    }
}

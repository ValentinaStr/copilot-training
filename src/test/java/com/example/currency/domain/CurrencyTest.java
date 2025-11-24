package com.example.currency.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CurrencyTest {

    @Test
    void shouldCreateCurrencyWithCode() {
        Currency currency = new Currency();
        currency.setCode("USD");
        
        assertEquals("USD", currency.getCode());
        assertTrue(currency.isEnabled()); // Default value
    }

    @Test
    void shouldUseNoArgsConstructor() {
        Currency currency = new Currency();
        
        assertNull(currency.getCode());
        assertTrue(currency.isEnabled()); // Default value is true
    }

    @Test
    void shouldSetFields() {
        Currency currency = new Currency();
        currency.setCode("EUR");
        currency.setEnabled(true);

        assertEquals("EUR", currency.getCode());
        assertTrue(currency.isEnabled());
    }

    @Test
    void shouldImplementEqualsAndHashCode() {
        Currency usd1 = new Currency();
        usd1.setCode("USD");
        
        Currency usd2 = new Currency();
        usd2.setCode("USD");
        
        Currency eur = new Currency();
        eur.setCode("EUR");

        assertEquals(usd1, usd2);
        assertEquals(usd1.hashCode(), usd2.hashCode());
        assertNotEquals(usd1, eur);
    }

    @Test
    void shouldGenerateToString() {
        Currency currency = new Currency();
        currency.setCode("GBP");
        
        String toString = currency.toString();

        assertTrue(toString.contains("GBP"));
    }

    @Test
    void shouldDisableCurrency() {
        Currency currency = new Currency();
        currency.setCode("JPY");
        currency.setEnabled(false);

        assertFalse(currency.isEnabled());
    }
}

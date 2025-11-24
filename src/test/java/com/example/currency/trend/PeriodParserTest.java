package com.example.currency.trend;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class PeriodParserTest {

    @Test
    void shouldParseHours() {
        Duration result = PeriodParser.parse("12H");
        
        assertEquals(Duration.ofHours(12), result);
    }

    @Test
    void shouldParseHoursLowercase() {
        Duration result = PeriodParser.parse("24h");
        
        assertEquals(Duration.ofHours(24), result);
    }

    @Test
    void shouldParseDays() {
        Duration result = PeriodParser.parse("10D");
        
        assertEquals(Duration.ofDays(10), result);
    }

    @Test
    void shouldParseDaysLowercase() {
        Duration result = PeriodParser.parse("7d");
        
        assertEquals(Duration.ofDays(7), result);
    }

    @Test
    void shouldParseMonths() {
        Duration result = PeriodParser.parse("3M");
        
        assertEquals(Duration.ofDays(3 * 30), result);
    }

    @Test
    void shouldParseMonthsLowercase() {
        Duration result = PeriodParser.parse("6m");
        
        assertEquals(Duration.ofDays(6 * 30), result);
    }

    @Test
    void shouldParseYears() {
        Duration result = PeriodParser.parse("1Y");
        
        assertEquals(Duration.ofDays(365), result);
    }

    @Test
    void shouldParseYearsLowercase() {
        Duration result = PeriodParser.parse("2y");
        
        assertEquals(Duration.ofDays(2 * 365), result);
    }

    @Test
    void shouldTrimWhitespace() {
        Duration result = PeriodParser.parse("  12H  ");
        
        assertEquals(Duration.ofHours(12), result);
    }

    @Test
    void shouldThrowOnNull() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse(null));
        
        assertEquals("Period must not be empty", ex.getMessage());
    }

    @Test
    void shouldThrowOnEmpty() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse(""));
        
        assertEquals("Period must not be empty", ex.getMessage());
    }

    @Test
    void shouldThrowOnBlank() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("   "));
        
        assertEquals("Period must not be empty", ex.getMessage());
    }

    @Test
    void shouldThrowOnZeroHours() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("0H"));
        
        assertEquals("Hours must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnNegativeHours() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("-5H"));
        
        assertEquals("Hours must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnZeroDays() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("0D"));
        
        assertEquals("Days must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnNegativeDays() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("-3D"));
        
        assertEquals("Days must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnZeroMonths() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("0M"));
        
        assertEquals("Months must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnNegativeMonths() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("-2M"));
        
        assertEquals("Months must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnZeroYears() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("0Y"));
        
        assertEquals("Years must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnNegativeYears() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("-1Y"));
        
        assertEquals("Years must be >=1", ex.getMessage());
    }

    @Test
    void shouldThrowOnInvalidFormat() {
        // "invalid" doesn't end with H/D/M/Y, so parseLong throws NumberFormatException
        assertThrows(NumberFormatException.class,
                () -> PeriodParser.parse("invalid"));
    }

    @Test
    void shouldThrowOnInvalidSuffix() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("5X"));
        
        assertEquals("Unsupported period format: 5X", ex.getMessage());
    }

    @Test
    void shouldThrowOnNoSuffix() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> PeriodParser.parse("123"));
        
        assertEquals("Unsupported period format: 123", ex.getMessage());
    }

    @Test
    void shouldThrowOnNonNumeric() {
        assertThrows(NumberFormatException.class,
                () -> PeriodParser.parse("abcH"));
    }
}

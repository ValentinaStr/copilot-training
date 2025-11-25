package com.example.currency.cache;

import com.example.currency.domain.ExchangeRate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RatesCacheServiceTest {

    @Mock
    private RedisTemplate<String, ExchangeRate> redisTemplate;

    @Mock
    private ValueOperations<String, ExchangeRate> valueOperations;

    private RatesCacheService cacheService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        cacheService = new RatesCacheService(redisTemplate);
    }

    @Test
    void shouldAddFirstRateToCache() {
        // Given
        ExchangeRate rate = createRate("USD", "EUR", "1.05", Instant.now());

        // When
        cacheService.updateIfFresher(rate);

        // Then
        assertEquals(1, cacheService.size());
        ExchangeRate cached = cacheService.get("USD", "EUR");
        assertNotNull(cached);
        assertEquals("USD", cached.getBaseCurrency());
        assertEquals("EUR", cached.getTargetCurrency());
        verify(valueOperations).set(eq("rate:USD:EUR"), eq(rate));
    }

    @Test
    void shouldUpdateWithFresherRate() {
        // Given
        Instant older = Instant.parse("2025-11-24T10:00:00Z");
        Instant newer = Instant.parse("2025-11-24T11:00:00Z");
        ExchangeRate oldRate = createRate("USD", "EUR", "1.05", older);
        ExchangeRate newRate = createRate("USD", "EUR", "1.06", newer);

        // When
        cacheService.updateIfFresher(oldRate);
        cacheService.updateIfFresher(newRate);

        // Then
        ExchangeRate cached = cacheService.get("USD", "EUR");
        assertEquals(new BigDecimal("1.06"), cached.getRate());
        assertEquals(newer, cached.getCollectedAt());
        verify(valueOperations, times(2)).set(anyString(), any(ExchangeRate.class));
    }

    @Test
    void shouldNotUpdateWithOlderRate() {
        // Given
        Instant newer = Instant.parse("2025-11-24T11:00:00Z");
        Instant older = Instant.parse("2025-11-24T10:00:00Z");
        ExchangeRate newRate = createRate("USD", "EUR", "1.06", newer);
        ExchangeRate oldRate = createRate("USD", "EUR", "1.05", older);

        // When
        cacheService.updateIfFresher(newRate);
        cacheService.updateIfFresher(oldRate);

        // Then
        ExchangeRate cached = cacheService.get("USD", "EUR");
        assertEquals(new BigDecimal("1.06"), cached.getRate());
        assertEquals(newer, cached.getCollectedAt());
        verify(valueOperations, times(1)).set(anyString(), any(ExchangeRate.class));
    }

    @Test
    void shouldIgnoreNullCandidate() {
        // When
        cacheService.updateIfFresher(null);

        // Then
        assertEquals(0, cacheService.size());
        verify(valueOperations, never()).set(anyString(), any());
    }

    @Test
    void shouldHandleNullTimestamps() {
        // Given
        ExchangeRate rateWithNullTimestamp = createRate("USD", "EUR", "1.05", null);
        ExchangeRate rateWithTimestamp = createRate("USD", "EUR", "1.06", Instant.now());

        // When - rate with null timestamp should not replace existing
        cacheService.updateIfFresher(rateWithTimestamp);
        cacheService.updateIfFresher(rateWithNullTimestamp);

        // Then
        ExchangeRate cached = cacheService.get("USD", "EUR");
        assertEquals(new BigDecimal("1.06"), cached.getRate());
        assertNotNull(cached.getCollectedAt());
    }

    @Test
    void shouldReplaceNullTimestampWithValid() {
        // Given
        ExchangeRate rateWithNullTimestamp = createRate("USD", "EUR", "1.05", null);
        ExchangeRate rateWithTimestamp = createRate("USD", "EUR", "1.06", Instant.now());

        // When - rate with valid timestamp should replace null timestamp
        cacheService.updateIfFresher(rateWithNullTimestamp);
        cacheService.updateIfFresher(rateWithTimestamp);

        // Then
        ExchangeRate cached = cacheService.get("USD", "EUR");
        assertEquals(new BigDecimal("1.06"), cached.getRate());
        assertNotNull(cached.getCollectedAt());
    }

    @Test
    void shouldGetFromInMemoryCache() {
        // Given
        ExchangeRate rate = createRate("GBP", "JPY", "188.50", Instant.now());
        cacheService.updateIfFresher(rate);

        // When
        ExchangeRate result = cacheService.get("GBP", "JPY");

        // Then
        assertNotNull(result);
        assertEquals("GBP", result.getBaseCurrency());
        assertEquals("JPY", result.getTargetCurrency());
        verify(valueOperations, never()).get(anyString()); // Should not check Redis
    }

    @Test
    void shouldGetFromRedisWhenNotInMemory() {
        // Given
        ExchangeRate redisRate = createRate("USD", "EUR", "1.05", Instant.now());
        when(valueOperations.get("rate:USD:EUR")).thenReturn(redisRate);

        // When
        ExchangeRate result = cacheService.get("USD", "EUR");

        // Then
        assertNotNull(result);
        assertEquals("USD", result.getBaseCurrency());
        assertEquals("EUR", result.getTargetCurrency());
        assertEquals(1, cacheService.size()); // Should warm in-memory cache
        verify(valueOperations).get("rate:USD:EUR");
    }

    @Test
    void shouldReturnNullWhenNotFoundAnywhere() {
        // Given
        when(valueOperations.get("rate:USD:XYZ")).thenReturn(null);

        // When
        ExchangeRate result = cacheService.get("USD", "XYZ");

        // Then
        assertNull(result);
        assertEquals(0, cacheService.size());
        verify(valueOperations).get("rate:USD:XYZ");
    }

    @Test
    void shouldHandleRedisSetFailureGracefully() {
        // Given
        ExchangeRate rate = createRate("USD", "EUR", "1.05", Instant.now());
        doThrow(new org.springframework.data.redis.RedisConnectionFailureException("Redis connection failed"))
                .when(valueOperations).set(anyString(), any(ExchangeRate.class));

        // When - should not throw exception
        assertDoesNotThrow(() -> cacheService.updateIfFresher(rate));

        // Then - should still update in-memory cache
        assertEquals(1, cacheService.size());
        ExchangeRate cached = cacheService.get("USD", "EUR");
        assertNotNull(cached);
    }

    @Test
    void shouldHandleRedisGetFailureGracefully() {
        // Given
        when(valueOperations.get("rate:USD:EUR"))
                .thenThrow(new org.springframework.data.redis.RedisConnectionFailureException("Redis connection failed"));

        // When - should not throw exception
        ExchangeRate result = assertDoesNotThrow(() -> cacheService.get("USD", "EUR"));

        // Then - should return null
        assertNull(result);
    }

    @Test
    void shouldHandleMultipleCurrencyPairs() {
        // Given
        ExchangeRate usdEur = createRate("USD", "EUR", "1.05", Instant.now());
        ExchangeRate gbpJpy = createRate("GBP", "JPY", "188.50", Instant.now());
        ExchangeRate eurUsd = createRate("EUR", "USD", "0.95", Instant.now());

        // When
        cacheService.updateIfFresher(usdEur);
        cacheService.updateIfFresher(gbpJpy);
        cacheService.updateIfFresher(eurUsd);

        // Then
        assertEquals(3, cacheService.size());
        assertNotNull(cacheService.get("USD", "EUR"));
        assertNotNull(cacheService.get("GBP", "JPY"));
        assertNotNull(cacheService.get("EUR", "USD"));
        assertNull(cacheService.get("USD", "GBP")); // Not cached
    }

    @Test
    void shouldBuildCorrectCacheKey() {
        // Given
        ExchangeRate rate = createRate("BTC", "USD", "45000.00", Instant.now());

        // When
        cacheService.updateIfFresher(rate);

        // Then
        verify(valueOperations).set(eq("rate:BTC:USD"), any(ExchangeRate.class));
        ExchangeRate result = cacheService.get("BTC", "USD");
        assertNotNull(result);
    }

    private ExchangeRate createRate(String base, String target, String rate, Instant collectedAt) {
        ExchangeRate exchangeRate = new ExchangeRate();
        exchangeRate.setBaseCurrency(base);
        exchangeRate.setTargetCurrency(target);
        exchangeRate.setRate(new BigDecimal(rate));
        exchangeRate.setCollectedAt(collectedAt);
        exchangeRate.setProvider("test-provider");
        exchangeRate.setIngestedAt(Instant.now());
        return exchangeRate;
    }
}

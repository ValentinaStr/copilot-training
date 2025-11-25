package com.example.currency.cache;

import com.example.currency.domain.ExchangeRate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RatesCacheService {

    private static final Logger log = LoggerFactory.getLogger(RatesCacheService.class);

    private final RedisTemplate<String, ExchangeRate> redisTemplate;

    private final Map<String, ExchangeRate> inMemory = new ConcurrentHashMap<>();

    public RatesCacheService(RedisTemplate<String, ExchangeRate> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void updateIfFresher(ExchangeRate candidate) {
        if (candidate == null) {
            return;
        }
        String key = buildKey(candidate.getBaseCurrency(), candidate.getTargetCurrency());
        ExchangeRate existing = inMemory.get(key);
        if (existing == null || isFresher(candidate, existing)) {
            inMemory.put(key, candidate);
            try {
                redisTemplate.opsForValue().set(key, candidate);
            }
            catch (org.springframework.data.redis.RedisConnectionFailureException e) {
                log.warn("Redis failed to update {}: {}", key, e.getMessage());
            }
        }
    }

    public ExchangeRate get(String base, String target) {
        String key = buildKey(base, target);
        ExchangeRate val = inMemory.get(key);
        if (val != null) {
            return val;
        }
        try {
            ExchangeRate redisVal = redisTemplate.opsForValue().get(key);
            if (redisVal != null) {
                inMemory.put(key, redisVal); // warm local
                return redisVal;
            }
        }
        catch (org.springframework.data.redis.RedisConnectionFailureException e) {
            log.debug("Redis get failed for {}: {}", key, e.getMessage());
        }
        return null;
    }

    private boolean isFresher(ExchangeRate a, ExchangeRate b) {
        if (a.getCollectedAt() == null) {
            return false;
        }
        if (b.getCollectedAt() == null) {
            return true;
        }
        return a.getCollectedAt().isAfter(b.getCollectedAt());
    }

    public int size() {
        return inMemory.size();
    }

    private String buildKey(String base, String target) {
        return "rate:" + base + ":" + target;
    }
}

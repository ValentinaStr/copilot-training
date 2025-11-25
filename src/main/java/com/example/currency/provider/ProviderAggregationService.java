package com.example.currency.provider;

import com.example.currency.cache.RatesCacheService;
import com.example.currency.domain.ExchangeRate;
import com.example.currency.exception.RateNotFoundException;
import com.example.currency.repository.CurrencyRepository;
import com.example.currency.repository.ExchangeRateRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderAggregationService {

    private static final Logger log = LoggerFactory.getLogger(ProviderAggregationService.class);

    private final List<RateProvider> providers;

    private final CurrencyRepository currencyRepository;

    private final ExchangeRateRepository exchangeRateRepository;

    private final RatesCacheService cacheService;

    public ProviderAggregationService(List<RateProvider> providers,
                                      CurrencyRepository currencyRepository,
                                      ExchangeRateRepository exchangeRateRepository,
                                      RatesCacheService cacheService) {
        this.providers = providers;
        this.currencyRepository = currencyRepository;
        this.exchangeRateRepository = exchangeRateRepository;
        this.cacheService = cacheService;
    }

    @Transactional
    public void refreshAll() {
        List<String> enabled = currencyRepository.findAll().stream().
                filter(c -> c.isEnabled()).
                map(c -> c.getCode()).
                collect(Collectors.toList());
        if (enabled.isEmpty()) {
            log.info("No enabled currencies to refresh");
            return;
        }
        List<ExchangeRate> collected = new ArrayList<>();
        for (RateProvider provider : providers) {
            try {
                List<ExchangeRate> rates = provider.fetchRates(enabled);
                collected.addAll(rates);
            }
            catch (RuntimeException e) {
                log.warn("Provider {} failed: {}", provider.getName(), e.getMessage());
            }
        }
        // persist
        collected.forEach(exchangeRateRepository::save);
        // aggregate latest (by collectedAt)
        collected.forEach(cacheService::updateIfFresher);
        
        log.info("Refreshed {} rates; latest cache size={}", collected.size(), cacheService.size());
    }

    public ExchangeRate getLatest(String base, String target) {
        ExchangeRate rate = cacheService.get(base, target);
        if (rate == null) {
            throw new RateNotFoundException(base, target);
        }
        return rate;
    }
}

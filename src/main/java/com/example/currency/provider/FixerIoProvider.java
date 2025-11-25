package com.example.currency.provider;

import com.example.currency.domain.ExchangeRate;
import io.github.resilience4j.retry.annotation.Retry;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@ConditionalOnProperty(prefix = "rates.external.fixer-io", name = "enabled", havingValue = "true")
public class FixerIoProvider implements RateProvider {

    private static final Logger log = LoggerFactory.getLogger(FixerIoProvider.class);

    private final WebClient webClient;

    private final String baseUrl;

    private final String apiKey;

    public FixerIoProvider(WebClient.Builder webClientBuilder,
            @Value("${rates.external.fixer-io.base-url:https://api.fixer.io}") String baseUrl,
            @Value("${rates.external.fixer-io.api-key:demo-key}") String apiKey) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.webClient = webClientBuilder.
                baseUrl(baseUrl).
                build();
    }

    @Override
    public String getName() {
        return "fixer-io";
    }

    @Override
    @Retry(name = "exchangeRateProvider", fallbackMethod = "fetchRatesFallback")
    public List<ExchangeRate> fetchRates(List<String> currencyCodes) {
        List<ExchangeRate> list = new ArrayList<>();
        if (currencyCodes.size() < 2) {
            return list;
        }
        String base = currencyCodes.get(0);
        String symbols = String.join(",", currencyCodes.subList(1, currencyCodes.size()));
        
        try {
            String url = "/latest?access_key=" + apiKey + "&base=" + base + "&symbols=" + symbols;
            Map<?, ?> resp = webClient.get().uri(url).retrieve().bodyToMono(Map.class).timeout(Duration.ofSeconds(5)).block();
            
            if (resp == null) {
                return list;
            }
            
            // Check if request was successful
            Object success = resp.get("success");
            if (success != null && !Boolean.TRUE.equals(success)) {
                log.warn("Fixer.io API returned success=false: {}", resp.get("error"));
                return list;
            }
            
            Object ratesObj = resp.get("rates");
            if (!(ratesObj instanceof Map)) {
                return list;
            }
            
            Map<?, ?> ratesMap = (Map<?, ?>) ratesObj;
            Instant now = Instant.now();
            
            for (int i = 1; i < currencyCodes.size(); i++) {
                String target = currencyCodes.get(i);
                Object value = ratesMap.get(target);
                if (value == null) {
                    continue;
                }
                
                try {
                    BigDecimal rateVal = new BigDecimal(value.toString()).setScale(6, RoundingMode.HALF_UP);
                    ExchangeRate rate = new ExchangeRate();
                    rate.setBaseCurrency(base);
                    rate.setTargetCurrency(target);
                    rate.setProvider(getName());
                    rate.setRate(rateVal);
                    rate.setCollectedAt(now);
                    rate.setIngestedAt(now);
                    list.add(rate);
                }
                catch (NumberFormatException e) {
                    log.warn("Failed to parse rate for {}->{}: {}", base, target, e.getMessage());
                }
            }
        }
        catch (org.springframework.web.reactive.function.client.WebClientException e) {
            log.warn("Failed to fetch rates from {}: {}", getName(), e.getMessage());
        }
        
        return list;
    }
    
    public List<ExchangeRate> fetchRatesFallback(List<String> currencyCodes, Exception e) {
        log.error("All retry attempts failed for currency codes {}: {}", currencyCodes, e.getMessage());
        return new ArrayList<>();
    }
}

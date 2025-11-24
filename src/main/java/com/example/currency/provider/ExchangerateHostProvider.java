package com.example.currency.provider;

import com.example.currency.domain.ExchangeRate;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "rates.external.exchangerate-host", name = "enabled", havingValue = "true")
public class ExchangerateHostProvider implements RateProvider {

    private static final Logger log = LoggerFactory.getLogger(ExchangerateHostProvider.class);

    private final WebClient webClient;
    private final String baseUrl;

    public ExchangerateHostProvider(@Value("${rates.external.exchangerate-host.base-url:https://api.exchangerate.host}") String baseUrl) {
        this.baseUrl = baseUrl;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public String getName() {
        return "exchangerate-host";
    }

    @Override
    @Retry(name = "exchangeRateProvider", fallbackMethod = "fetchRatesFallback")
    public List<ExchangeRate> fetchRates(List<String> currencyCodes) {
        List<ExchangeRate> list = new ArrayList<>();
        if (currencyCodes.size() < 2) {
            return list;
        }
        String base = currencyCodes.get(0); // naive base selection
        for (int i = 1; i < currencyCodes.size(); i++) {
            String target = currencyCodes.get(i);
            try {
                String url = "/latest?base=" + base + "&symbols=" + target;
                Map<?,?> resp = webClient.get()
                        .uri(url)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .timeout(Duration.ofSeconds(5))
                        .block();
                
                if (resp == null) {
                    continue;
                }
                Object ratesObj = resp.get("rates");
                if (!(ratesObj instanceof Map)) {
                    continue;
                }
                Map<?,?> ratesMap = (Map<?,?>) ratesObj;
                Object value = ratesMap.get(target);
                if (value == null) {
                    continue;
                }
                BigDecimal rateVal = new BigDecimal(value.toString()).setScale(6, RoundingMode.HALF_UP);
                ExchangeRate rate = new ExchangeRate();
                rate.setBaseCurrency(base);
                rate.setTargetCurrency(target);
                rate.setProvider(getName());
                rate.setRate(rateVal);
                Instant now = Instant.now();
                rate.setCollectedAt(now);
                rate.setIngestedAt(now);
                list.add(rate);
            } catch (Exception e) {
                log.warn("Failed to fetch {}->{} from {}: {}", base, target, getName(), e.getMessage());
            }
        }
        return list;
    }
    
    public List<ExchangeRate> fetchRatesFallback(List<String> currencyCodes, Exception e) {
        log.error("All retry attempts failed for currency codes {}: {}", currencyCodes, e.getMessage());
        return new ArrayList<>();
    }
}

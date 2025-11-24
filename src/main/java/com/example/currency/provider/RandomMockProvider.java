package com.example.currency.provider;

import com.example.currency.domain.ExchangeRate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class RandomMockProvider implements RateProvider {

    private static final Logger log = LoggerFactory.getLogger(RandomMockProvider.class);
    private final Random random = new Random();

    @Override
    public String getName() {
        return "random-mock";
    }

    @Override
    public List<ExchangeRate> fetchRates(List<String> currencyCodes) {
        List<ExchangeRate> list = new ArrayList<>();
        if (currencyCodes.size() < 2) {
            return list;
        }
        String base = currencyCodes.get(0); // naive base selection
        for (int i = 1; i < currencyCodes.size(); i++) {
            String target = currencyCodes.get(i);
            ExchangeRate rate = new ExchangeRate();
            rate.setBaseCurrency(base);
            rate.setTargetCurrency(target);
            rate.setProvider(getName());
            rate.setRate(BigDecimal.valueOf(0.5 + (1.5 - 0.5) * random.nextDouble()).setScale(6, RoundingMode.HALF_UP));
            Instant now = Instant.now();
            rate.setCollectedAt(now);
            rate.setIngestedAt(now);
            list.add(rate);
        }
        log.debug("Generated {} mock rates", list.size());
        return list;
    }
}

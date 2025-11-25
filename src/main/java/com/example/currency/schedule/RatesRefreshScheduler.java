package com.example.currency.schedule;

import com.example.currency.provider.ProviderAggregationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RatesRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(RatesRefreshScheduler.class);

    private final ProviderAggregationService aggregationService;

    public RatesRefreshScheduler(ProviderAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @Scheduled(cron = "0 0 * * * *")
    public void hourlyRefresh() {
        log.info("Scheduled hourly refresh start");
        aggregationService.refreshAll();
    }
}

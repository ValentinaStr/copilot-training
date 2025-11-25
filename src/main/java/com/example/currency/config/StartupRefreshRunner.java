package com.example.currency.config;

import com.example.currency.provider.ProviderAggregationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupRefreshRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupRefreshRunner.class);

    private final ProviderAggregationService aggregationService;

    public StartupRefreshRunner(ProviderAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @Override
    public void run(String... args) {
        log.info("Triggering initial refresh of exchange rates on startup...");
        try {
            aggregationService.refreshAll();
            log.info("Startup refresh completed successfully");
        }
        catch (RuntimeException e) {
            log.error("Failed to refresh rates on startup: {}", e.getMessage(), e);
        }
    }
}

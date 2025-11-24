package com.example.currency.config;

import com.example.currency.provider.ProviderAggregationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StartupRefreshRunnerTest {

    @Mock
    private ProviderAggregationService aggregationService;

    @InjectMocks
    private StartupRefreshRunner runner;

    @Test
    void shouldRefreshOnStartup() throws Exception {
        runner.run();

        verify(aggregationService, times(1)).refreshAll();
    }

    @Test
    void shouldHandleRefreshException() throws Exception {
        doThrow(new RuntimeException("Provider unavailable"))
                .when(aggregationService).refreshAll();

        runner.run();

        verify(aggregationService, times(1)).refreshAll();
    }
}

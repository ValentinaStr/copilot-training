package com.example.currency.provider;

import com.example.currency.domain.ExchangeRate;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * WireMock integration tests to validate requests to external provider endpoints.
 * Tests verify that our application correctly calls external APIs with proper parameters,
 * handles responses, and processes errors according to requirements.
 */
class ExternalProviderWireMockTest {

    private WireMockServer wireMockServer;
    private ExchangerateHostProvider provider;

    @BeforeEach
    void setUp() {
        // Start WireMock on dynamic port to avoid conflicts
        wireMockServer = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMockServer.start();
        WireMock.configureFor("localhost", wireMockServer.port());

        // Create provider pointing to WireMock server
        String baseUrl = "http://localhost:" + wireMockServer.port();
        provider = new ExchangerateHostProvider(WebClient.builder(), baseUrl);
    }

    @AfterEach
    void tearDown() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            wireMockServer.stop();
        }
    }

    @Test
    void shouldSendCorrectRequestToExternalApi() {
        // Given: WireMock stub with successful response
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "base": "USD",
                                    "rates": {
                                        "EUR": 0.85
                                    }
                                }
                                """)));

        // When: Fetch rates
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));

        // Then: Verify request was made with correct parameters
        verify(getRequestedFor(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR")));

        // And: Response is correctly parsed
        assertEquals(1, rates.size());
        ExchangeRate rate = rates.get(0);
        assertEquals("USD", rate.getBaseCurrency());
        assertEquals("EUR", rate.getTargetCurrency());
        assertEquals("exchangerate-host", rate.getProvider());
        assertNotNull(rate.getRate());
        assertNotNull(rate.getCollectedAt());
    }

    @Test
    void shouldHandleMultipleCurrencyPairs() {
        // Given: Stubs for USD->EUR and USD->GBP
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "base": "USD",
                                    "rates": {"EUR": 0.85}
                                }
                                """)));

        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("GBP"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "base": "USD",
                                    "rates": {"GBP": 0.73}
                                }
                                """)));

        // When: Fetch multiple rates
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR", "GBP"));

        // Then: All requests are made
        verify(exactly(2), getRequestedFor(urlPathEqualTo("/latest")));
        assertEquals(2, rates.size());
    }

    @Test
    void shouldHandleApiErrors() {
        // Given: API returns 500 error
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        // When: Fetch rates
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));

        // Then: Request was attempted
        verify(getRequestedFor(urlPathEqualTo("/latest")));

        // And: Empty list returned (error handled gracefully)
        assertTrue(rates.isEmpty());
    }

    @Test
    void shouldHandleMissingRatesInResponse() {
        // Given: API returns response without rates field
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "base": "USD",
                                    "date": "2025-11-20"
                                }
                                """)));

        // When: Fetch rates
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));

        // Then: Request was made
        verify(getRequestedFor(urlPathEqualTo("/latest")));

        // And: No rates extracted (invalid response structure)
        assertTrue(rates.isEmpty());
    }

    @Test
    void shouldValidateRequestHeaders() {
        // Given: WireMock stub
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "base": "USD",
                                    "rates": {"EUR": 0.85}
                                }
                                """)));

        // When: Fetch rates
        provider.fetchRates(List.of("USD", "EUR"));

        // Then: Verify Accept header is sent
        verify(getRequestedFor(urlPathEqualTo("/latest"))
                .withHeader("Accept", equalTo("*/*")));
    }

    @Test
    void shouldHandleNullResponse() {
        // Given: API returns null body (connection issue simulation)
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("")));

        // When: Fetch rates
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));

        // Then: Empty list returned (null handled gracefully)
        assertTrue(rates.isEmpty());
    }

    @Test
    void shouldUseDynamicCurrencyCodes() {
        // Given: Stub for any base/symbols combination
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", matching("[A-Z]{3}"))
                .withQueryParam("symbols", matching("[A-Z]{3}"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "base": "JPY",
                                    "rates": {"CHF": 0.0068}
                                }
                                """)));

        // When: Fetch with different currency pair
        List<ExchangeRate> rates = provider.fetchRates(List.of("JPY", "CHF"));

        // Then: Request made with JPY and CHF
        verify(getRequestedFor(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("JPY"))
                .withQueryParam("symbols", equalTo("CHF")));

        assertEquals(1, rates.size());
        assertEquals("JPY", rates.get(0).getBaseCurrency());
        assertEquals("CHF", rates.get(0).getTargetCurrency());
    }
}

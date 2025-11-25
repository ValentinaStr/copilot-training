package com.example.currency.provider;

import com.example.currency.domain.ExchangeRate;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

class FixerIoProviderWireMockTest {

    private WireMockServer wireMockServer;
    private FixerIoProvider provider;

    @BeforeEach
    void setUp() {
        wireMockServer = new WireMockServer(8092);
        wireMockServer.start();
        WireMock.configureFor("localhost", 8092);
        
        provider = new FixerIoProvider(WebClient.builder(), "http://localhost:8092", "test-api-key");
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void shouldFetchRatesSuccessfully() {
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("access_key", equalTo("test-api-key"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR,GBP"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "success": true,
                                    "timestamp": 1519296206,
                                    "base": "USD",
                                    "date": "2024-11-24",
                                    "rates": {
                                        "EUR": 0.85,
                                        "GBP": 0.75
                                    }
                                }
                                """)));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR", "GBP"));

        assertThat(rates).hasSize(2);
        
        ExchangeRate eurRate = rates.stream()
                .filter(r -> "EUR".equals(r.getTargetCurrency()))
                .findFirst()
                .orElseThrow();
        assertThat(eurRate.getBaseCurrency()).isEqualTo("USD");
        assertThat(eurRate.getRate()).isEqualByComparingTo(new BigDecimal("0.850000"));
        assertThat(eurRate.getProvider()).isEqualTo("fixer-io");
        
        ExchangeRate gbpRate = rates.stream()
                .filter(r -> "GBP".equals(r.getTargetCurrency()))
                .findFirst()
                .orElseThrow();
        assertThat(gbpRate.getRate()).isEqualByComparingTo(new BigDecimal("0.750000"));
    }

    @Test
    void shouldReturnEmptyListWhenApiReturnsSuccessFalse() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "success": false,
                                    "error": {
                                        "code": 101,
                                        "type": "invalid_access_key",
                                        "info": "You have not supplied a valid API Access Key."
                                    }
                                }
                                """)));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));

        assertThat(rates).isEmpty();
    }

    @Test
    void shouldHandleMissingRatesInResponse() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "success": true,
                                    "base": "USD",
                                    "date": "2024-11-24"
                                }
                                """)));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));

        assertThat(rates).isEmpty();
    }

    @Test
    void shouldHandlePartialRatesInResponse() {
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("symbols", equalTo("EUR,GBP,JPY"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "success": true,
                                    "base": "USD",
                                    "rates": {
                                        "EUR": 0.85,
                                        "JPY": 110.5
                                    }
                                }
                                """)));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR", "GBP", "JPY"));

        // GBP is missing in response, should only return EUR and JPY
        assertThat(rates).hasSize(2);
        assertThat(rates).extracting(ExchangeRate::getTargetCurrency)
                .containsExactlyInAnyOrder("EUR", "JPY");
    }

    @Test
    void shouldHandleInvalidRateValues() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "success": true,
                                    "base": "USD",
                                    "rates": {
                                        "EUR": "invalid",
                                        "GBP": 0.75
                                    }
                                }
                                """)));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR", "GBP"));

        // EUR should be skipped due to invalid value, only GBP should be returned
        assertThat(rates).hasSize(1);
        assertThat(rates.get(0).getTargetCurrency()).isEqualTo("GBP");
    }

    @Test
    void shouldHandleServerError() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));

        assertThat(rates).isEmpty();
    }

    @Test
    void shouldReturnEmptyListWhenLessThanTwoCurrencies() {
        List<ExchangeRate> rates = provider.fetchRates(List.of("USD"));

        assertThat(rates).isEmpty();
        verify(0, getRequestedFor(urlPathEqualTo("/latest")));
    }

    @Test
    void shouldHandleMultipleCurrencies() {
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("symbols", equalTo("EUR,GBP,JPY,CHF"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "success": true,
                                    "base": "USD",
                                    "rates": {
                                        "EUR": 0.85,
                                        "GBP": 0.75,
                                        "JPY": 110.5,
                                        "CHF": 0.92
                                    }
                                }
                                """)));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR", "GBP", "JPY", "CHF"));

        assertThat(rates).hasSize(4);
        assertThat(rates).allMatch(r -> "USD".equals(r.getBaseCurrency()));
        assertThat(rates).allMatch(r -> "fixer-io".equals(r.getProvider()));
        assertThat(rates).allMatch(r -> r.getCollectedAt() != null);
        assertThat(rates).allMatch(r -> r.getIngestedAt() != null);
    }

    @Test
    void shouldVerifyCorrectApiKeyIsUsed() {
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("access_key", equalTo("test-api-key"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                    "success": true,
                                    "base": "USD",
                                    "rates": {"EUR": 0.85}
                                }
                                """)));

        provider.fetchRates(List.of("USD", "EUR"));

        verify(getRequestedFor(urlPathEqualTo("/latest"))
                .withQueryParam("access_key", equalTo("test-api-key")));
    }

    @Test
    void shouldHandleEmptyResponse() {
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("access_key", equalTo("test-api-key"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR"))
                .willReturn(aResponse()
                        .withStatus(204)));

        List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));
        
        assertThat(rates).isEmpty();
    }
}

package com.example.currency.provider;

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

class ExchangerateHostProviderWireMockTest {

    private WireMockServer wireMockServer;
    private ExchangerateHostProvider provider;

    @BeforeEach
    void setup() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().port(8089));
        wireMockServer.start();
        WireMock.configureFor("localhost", 8089);
        
        provider = new ExchangerateHostProvider(WebClient.builder(), "http://localhost:8089");
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void shouldFetchRatesSuccessfully() {
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"success\":true,\"rates\":{\"EUR\":0.85},\"base\":\"USD\"}")));

        var rates = provider.fetchRates(List.of("USD", "EUR"));

        assertEquals(1, rates.size());
        assertEquals("USD", rates.get(0).getBaseCurrency());
        assertEquals("EUR", rates.get(0).getTargetCurrency());
        assertEquals("exchangerate-host", rates.get(0).getProvider());
    }

    @Test
    void shouldHandleServerError() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        var rates = provider.fetchRates(List.of("USD", "EUR"));

        assertTrue(rates.isEmpty());
    }

    @Test
    void shouldHandleNotFound() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withBody("Not Found")));

        var rates = provider.fetchRates(List.of("USD", "EUR"));

        assertTrue(rates.isEmpty());
    }

    @Test
    void shouldHandleInvalidJson() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("invalid json")));

        var rates = provider.fetchRates(List.of("USD", "EUR"));

        assertTrue(rates.isEmpty());
    }

    @Test
    void shouldHandleTimeout() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withFixedDelay(6000) // 6 seconds, timeout is 5
                        .withBody("{\"success\":true,\"rates\":{\"EUR\":0.85}}")));

        var rates = provider.fetchRates(List.of("USD", "EUR"));

        assertTrue(rates.isEmpty());
    }
}

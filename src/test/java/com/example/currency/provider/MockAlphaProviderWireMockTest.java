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

class MockAlphaProviderWireMockTest {

    private WireMockServer wireMockServer;
    private MockAlphaProvider provider;

    @BeforeEach
    void setup() {
        wireMockServer = new WireMockServer(WireMockConfiguration.wireMockConfig().port(8091));
        wireMockServer.start();
        WireMock.configureFor("localhost", 8091);
        
        provider = new MockAlphaProvider(WebClient.builder(), "http://localhost:8091");
    }

    @AfterEach
    void tearDown() {
        wireMockServer.stop();
    }

    @Test
    void shouldFetchRandomRates() {
        stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("GBP"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"success\":true,\"rates\":{\"GBP\":1.234567},\"base\":\"USD\"}")));

        var rates = provider.fetchRates(List.of("USD", "GBP"));

        assertEquals(1, rates.size());
        assertEquals("USD", rates.get(0).getBaseCurrency());
        assertEquals("GBP", rates.get(0).getTargetCurrency());
        assertEquals("mock-alpha", rates.get(0).getProvider());
    }

    @Test
    void shouldReturnEmptyOnError() {
        stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse()
                        .withStatus(503)
                        .withBody("Service Unavailable")));

        var rates = provider.fetchRates(List.of("USD", "GBP"));

        assertTrue(rates.isEmpty());
    }
}

package com.example.currency.api.rates;

import com.example.currency.domain.ExchangeRate;
import com.example.currency.provider.ProviderAggregationService;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import com.example.currency.api.dto.ConversionResponse;

@RestController
@RequestMapping("/api/v1/currencies/exchange-rates")
@Tag(name = "Exchange Rates", description = "Convert amounts using latest cached rates")
public class ExchangeRateController {

    private final ProviderAggregationService aggregationService;

    public ExchangeRateController(ProviderAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @GetMapping
    @Operation(summary = "Convert amount",
        description = "Converts an amount from one currency to another using the latest cached rate.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Conversion successful"),
            @ApiResponse(responseCode = "404", description = "Rate not found", content = @Content)
        })
    public ResponseEntity<?> convert(@RequestParam @Parameter(description = "Amount in base currency") BigDecimal amount,
                                     @RequestParam @Parameter(description = "Base currency code") String from,
                                     @RequestParam @Parameter(description = "Target currency code") String to) {
        ExchangeRate rate = aggregationService.getLatest(from, to);
        if (rate == null) {
            return ResponseEntity.notFound().build();
        }
        BigDecimal converted = amount.multiply(rate.getRate());
        return ResponseEntity.ok(new ConversionResponse(from, to, amount, rate.getRate(), converted));
    }
}

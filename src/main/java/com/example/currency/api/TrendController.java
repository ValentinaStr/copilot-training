package com.example.currency.api;

import com.example.currency.api.dto.TrendResponse;
import com.example.currency.domain.ExchangeRate;
import com.example.currency.exception.InsufficientDataException;
import com.example.currency.exception.InvalidPeriodException;
import com.example.currency.repository.ExchangeRateRepository;
import com.example.currency.trend.PeriodParser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/currencies/trends")
@Tag(name = "Trends", description = "Calculate percentage change over a time window")
public class TrendController {

    private static final int PERCENTAGE_MULTIPLIER = 100;

    private final ExchangeRateRepository exchangeRateRepository;

    private final List<String> allowedPeriods;

    public TrendController(ExchangeRateRepository exchangeRateRepository,
                           @Value("${rates.trend.allowed-periods}") String allowedPeriodsStr) {
        this.exchangeRateRepository = exchangeRateRepository;
        this.allowedPeriods = Arrays.asList(allowedPeriodsStr.split(","));
    }

    @GetMapping
    @Operation(summary = "Get trend",
            description = "Computes percentage change for a currency pair over supplied period (e.g. 12H, 10D).",
            responses = {
                @ApiResponse(responseCode = "200", description = "Trend calculated"),
                @ApiResponse(responseCode = "400", description = "Invalid period", content = @Content),
                @ApiResponse(responseCode = "404", description = "Insufficient data", content = @Content)
            })
    public ResponseEntity<TrendResponse> trend(@RequestParam @Parameter(description = "Base currency code") String from,
                                   @RequestParam @Parameter(description = "Target currency code") String to,
                                   @RequestParam @Parameter(description = "Window period code") String period) {
        if (!allowedPeriods.contains(period)) {
            throw new InvalidPeriodException(String.join(",", allowedPeriods));
        }
        Duration window = PeriodParser.parse(period);
        Instant end = Instant.now();
        Instant start = end.minus(window);
        List<ExchangeRate> series = exchangeRateRepository.
                findByBaseCurrencyAndTargetCurrencyAndCollectedAtBetweenOrderByCollectedAtAsc(from, to, start, end);
        if (series.isEmpty()) {
            throw new InsufficientDataException(from, to, period);
        }
        ExchangeRate first = series.get(0);
        ExchangeRate last = series.get(series.size() - 1);
        if (first.getRate() == null || last.getRate() == null) {
            throw new InsufficientDataException(from, to, period);
        }
        BigDecimal change = last.getRate().subtract(first.getRate());
        BigDecimal pct = BigDecimal.ZERO;
        if (first.getRate().compareTo(BigDecimal.ZERO) != 0) {
            pct = change.divide(first.getRate(), 8, RoundingMode.HALF_UP).
                multiply(BigDecimal.valueOf(PERCENTAGE_MULTIPLIER)).
                setScale(4, RoundingMode.HALF_UP);
        }
        return ResponseEntity.ok(new TrendResponse(
                from, to, period,
                first.getRate(), last.getRate(),
                change.setScale(6, RoundingMode.HALF_UP), pct));
    }
}

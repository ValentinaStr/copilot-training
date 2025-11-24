package com.example.mockprovider;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@RestController
public class RatesController {

    private final Random random = new Random();

    @GetMapping("/latest")
    public Map<String, Object> getLatestRates(
            @RequestParam(required = false, defaultValue = "USD") String base,
            @RequestParam(required = false) String symbols) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("base", base);
        
        Map<String, BigDecimal> rates = new HashMap<>();
        
        if (symbols != null && !symbols.isEmpty()) {
            String[] symbolArray = symbols.split(",");
            for (String symbol : symbolArray) {
                rates.put(symbol.trim(), generateRandomRate());
            }
        } else {
            // Default symbols with slightly different range
            rates.put("EUR", generateRandomRate());
            rates.put("GBP", generateRandomRate());
            rates.put("CHF", generateRandomRate());
        }
        
        response.put("rates", rates);
        return response;
    }

    private BigDecimal generateRandomRate() {
        // Generate random rate between 0.8 and 1.5
        double randomValue = 0.8 + (0.7 * random.nextDouble());
        return BigDecimal.valueOf(randomValue).setScale(6, RoundingMode.HALF_UP);
    }
}

package com.example.currency.exception;

public class RateNotFoundException extends RuntimeException {
    
    public RateNotFoundException(String baseCurrency, String targetCurrency) {
        super(String.format("Exchange rate not found for %s -> %s", baseCurrency, targetCurrency));
    }
    
    public RateNotFoundException(String message) {
        super(message);
    }
}

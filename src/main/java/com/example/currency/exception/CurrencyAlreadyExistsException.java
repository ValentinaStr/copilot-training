package com.example.currency.exception;

public class CurrencyAlreadyExistsException extends RuntimeException {
    
    public CurrencyAlreadyExistsException(String currencyCode) {
        super(String.format("Currency already exists: %s", currencyCode));
    }
}

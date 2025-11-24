package com.example.currency.exception;

public class InsufficientDataException extends RuntimeException {
    
    public InsufficientDataException(String message) {
        super(message);
    }
    
    public InsufficientDataException(String from, String to, String period) {
        super(String.format("Insufficient data for trend calculation: %s -> %s over %s", from, to, period));
    }
}

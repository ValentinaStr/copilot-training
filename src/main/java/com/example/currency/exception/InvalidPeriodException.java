package com.example.currency.exception;

public class InvalidPeriodException extends RuntimeException {
    
    private final String allowedPeriods;
    
    public InvalidPeriodException(String allowedPeriods) {
        super("Invalid period. Allowed periods: " + allowedPeriods);
        this.allowedPeriods = allowedPeriods;
    }
    
    public String getAllowedPeriods() {
        return allowedPeriods;
    }
}

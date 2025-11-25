package com.example.currency.trend;

import java.time.Duration;
import java.util.Locale;

public final class PeriodParser {

    private static final int DAYS_IN_MONTH = 30;

    private static final int DAYS_IN_YEAR = 365;
    
    private PeriodParser() { }

    public static Duration parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Period must not be empty");
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if (upper.endsWith("H")) {
            long h = Long.parseLong(upper.substring(0, upper.length() - 1));
            if (h < 1) {
                throw new IllegalArgumentException("Hours must be >=1");
            }
            return Duration.ofHours(h);
        }
        if (upper.endsWith("D")) {
            long d = Long.parseLong(upper.substring(0, upper.length() - 1));
            if (d < 1) {
                throw new IllegalArgumentException("Days must be >=1");
            }
            return Duration.ofDays(d);
        }
        if (upper.endsWith("M")) {
            long m = Long.parseLong(upper.substring(0, upper.length() - 1));
            if (m < 1) {
                throw new IllegalArgumentException("Months must be >=1");
            }
            // approximate month as 30 days for trend window
            return Duration.ofDays(m * DAYS_IN_MONTH);
        }
        if (upper.endsWith("Y")) {
            long y = Long.parseLong(upper.substring(0, upper.length() - 1));
            if (y < 1) {
                throw new IllegalArgumentException("Years must be >=1");
            }
            return Duration.ofDays(y * DAYS_IN_YEAR);
        }
        throw new IllegalArgumentException("Unsupported period format: " + raw);
    }
}

package com.example.currency.api.dto;

import java.math.BigDecimal;

public record TrendResponse(String base,
                            String target,
                            String period,
                            BigDecimal startRate,
                            BigDecimal endRate,
                            BigDecimal change,
                            BigDecimal percentChange) { }

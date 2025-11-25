package com.example.currency.api.dto;

import java.math.BigDecimal;

public record ConversionResponse(String base,
                                 String target,
                                 BigDecimal amount,
                                 BigDecimal rate,
                                 BigDecimal converted) { }

package com.example.currency.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CurrencyCreateRequest(
        @NotBlank(message = "Currency code cannot be blank")
        @Size(min = 3, max = 3, message = "Currency code must be exactly 3 characters")
        @Pattern(regexp = "[A-Z]{3}", message = "Currency code must contain only uppercase letters")
        String code
) { }

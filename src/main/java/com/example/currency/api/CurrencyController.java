package com.example.currency.api;

import com.example.currency.domain.Currency;
import com.example.currency.service.CurrencyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/currencies")
@Tag(name = "Currencies", description = "Manage supported currencies")
public class CurrencyController {

    private final CurrencyService currencyService;

    public CurrencyController(CurrencyService currencyService) {
        this.currencyService = currencyService;
    }

    @GetMapping
    @Operation(summary = "List all currencies", description = "Returns all enabled/disabled currencies.",
        responses = {
            @ApiResponse(responseCode = "200", description = "List returned")
        })
    public ResponseEntity<List<Currency>> list() {
        return ResponseEntity.ok(currencyService.listAll());
    }

    @PostMapping
    @Operation(summary = "Create currency",
            description = "Adds a new 3-letter ISO-like currency code.",
        responses = {
            @ApiResponse(responseCode = "201", description = "Created",
                    content = @Content(schema = @Schema(implementation = Currency.class))),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
            @ApiResponse(responseCode = "409", description = "Currency already exists", content = @Content)
        })
    public ResponseEntity<?> create(@Valid @RequestBody
            @Parameter(description = "Currency create request body") CurrencyCreateRequest request) {
        String code = request.code();
        if (code == null || code.length() != 3 || !code.equals(code.toUpperCase())) {
            return ResponseEntity.badRequest().body(Map.of("error","Currency code must be 3 uppercase letters"));
        }
        return currencyService.addCurrency(code)
                .<ResponseEntity<?>>map(c -> ResponseEntity.status(HttpStatus.CREATED).body(c))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("error","Currency already exists")));
    }
}

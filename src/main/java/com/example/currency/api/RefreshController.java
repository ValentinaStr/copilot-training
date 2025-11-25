package com.example.currency.api;

import com.example.currency.provider.ProviderAggregationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/currencies/refresh")
@Tag(name = "Refresh", description = "Manually trigger provider aggregation and cache update")
public class RefreshController {

    private final ProviderAggregationService aggregationService;

    public RefreshController(ProviderAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @PostMapping
    @Operation(summary = "Trigger refresh", description = "Aggregates rates from all enabled providers asynchronously.",
            responses = {
                @ApiResponse(responseCode = "202", description = "Refresh accepted")
            })
    public ResponseEntity<Void> refresh() {
        aggregationService.refreshAll();
        return ResponseEntity.accepted().build();
    }
}

# Provider Package - Agent Guide

## Purpose
This package contains implementations of exchange rate providers - both external API integrations and mock providers for testing/development.

## Architecture Pattern
**Strategy Pattern**: All providers implement `RateProvider` interface, allowing runtime selection and aggregation.

## Provider Types

### External Providers (Production)
1. **ExchangerateHostProvider** - Free API integration
   - Base URL: `https://api.exchangerate.host`
   - Enabled by default
   - No API key required
   - Known issue: SSL certificate errors in some environments

2. **FixerIoProvider** - Commercial API integration
   - Base URL: `https://api.fixer.io`
   - Disabled by default (requires API key)
   - Configuration: `rates.external.fixer-io.enabled=true`
   - API key: `${FIXER_API_KEY}` environment variable

### Mock Providers (Development/Testing)
1. **MockAlphaProvider** - HTTP mock service
   - Docker container on port 8081
   - DNS: `mock-provider-alpha`
   - Returns semi-random rates

2. **MockBetaProvider** - HTTP mock service
   - Docker container on port 8082
   - DNS: `mock-provider-beta`
   - Returns semi-random rates

3. **RandomMockProvider** - In-memory mock
   - No external dependencies
   - Generates random rates on each call
   - Always available as fallback

## Key Components

### ProviderAggregationService
**Responsibility**: Orchestrate all providers, select best rates, manage cache
```java
public List<ExchangeRate> refreshRates(List<String> currencies)
public ExchangeRate getLatest(String from, String to)
```

**Logic**:
1. Fetch rates from all enabled providers in parallel
2. Flatten results into single list
3. Store in database (ExchangeRateRepository)
4. Update cache (RatesCacheService)
5. Return aggregated rates

### RateProvider Interface
```java
public interface RateProvider {
    String getName();
    List<ExchangeRate> fetchRates(List<String> currencyCodes);
}
```

## Implementation Guidelines

### Adding New Provider
1. **Create provider class**:
```java
@Component
@ConditionalOnProperty(prefix = "rates.external.your-provider", name = "enabled")
public class YourProvider implements RateProvider {
    // Implementation
}
```

2. **Add configuration** (application.yml):
```yaml
rates:
  external:
    your-provider:
      enabled: false
      base-url: https://api.example.com
      api-key: ${YOUR_API_KEY:demo}
```

3. **Implement fetchRates**:
   - Use `WebClient` for HTTP calls
   - Add `@Retry` annotation with fallback
   - Return `List<ExchangeRate>` (empty list on error)
   - Log warnings, don't throw exceptions

4. **Create tests**:
   - Unit tests: `YourProviderTest.java`
   - WireMock tests: `YourProviderWireMockTest.java`

### Error Handling Pattern
```java
@Retry(name = "exchangeRateProvider", fallbackMethod = "fetchRatesFallback")
public List<ExchangeRate> fetchRates(List<String> currencyCodes) {
    try {
        // HTTP call
        // Parse response
        // Return rates
    } catch (Exception e) {
        log.warn("Failed to fetch from {}: {}", getName(), e.getMessage());
        return new ArrayList<>();
    }
}

public List<ExchangeRate> fetchRatesFallback(List<String> currencyCodes, Exception e) {
    log.error("All retry attempts failed for {}: {}", getName(), e.getMessage());
    return new ArrayList<>();
}
```

## Testing Strategy

### Unit Tests (Fast)
- Mock WebClient
- Test basic logic
- Verify getName() returns correct string
- Test empty/null inputs

### WireMock Tests (Integration)
**Required scenarios**:
1. ✅ Successful response with multiple currencies
2. ✅ API error responses (4xx, 5xx)
3. ✅ Invalid/missing data in response
4. ✅ Partial currency data
5. ✅ Network timeouts
6. ✅ Authentication errors (if applicable)

**Example**:
```java
@Test
void shouldFetchRatesSuccessfully() {
    stubFor(get(urlPathEqualTo("/latest"))
            .willReturn(aResponse()
                    .withStatus(200)
                    .withBody("{\"rates\":{\"EUR\":0.85}}")));
    
    List<ExchangeRate> rates = provider.fetchRates(List.of("USD", "EUR"));
    
    assertThat(rates).hasSize(1);
    assertThat(rates.get(0).getRate()).isEqualByComparingTo(new BigDecimal("0.85"));
}
```

## Configuration Management

### Enable/Disable Providers
**Via application.yml**:
```yaml
rates:
  external:
    exchangerate-host:
      enabled: true  # Enable
    fixer-io:
      enabled: false  # Disable
```

**Via environment variable**:
```bash
RATES_EXTERNAL_FIXERIO_ENABLED=true
RATES_EXTERNAL_FIXERIO_APIKEY=your-api-key
```

### Test Profile
All external providers disabled in `application-test.yml`:
```yaml
rates:
  external:
    exchangerate-host:
      enabled: false
    fixer-io:
      enabled: false
```

## Resilience Configuration

### Retry Policy (application.yml)
```yaml
resilience4j:
  retry:
    instances:
      exchangeRateProvider:
        max-attempts: 3
        wait-duration: 2s
        enable-exponential-backoff: true
        exponential-backoff-multiplier: 2
        retry-exceptions:
          - org.springframework.web.reactive.function.client.WebClientRequestException
          - org.springframework.web.reactive.function.client.WebClientResponseException
          - java.util.concurrent.TimeoutException
```

**Usage**: Add `@Retry(name = "exchangeRateProvider", fallbackMethod = "fetchRatesFallback")` annotation to provider methods.

## Common Issues

### SSL Certificate Errors
**Symptom**: `SSLHandshakeException: PKIX path building failed`
**Cause**: Self-signed or untrusted certificates
**Solutions**:
1. Add certificate to Java truststore (production)
2. Disable SSL validation (development only, not recommended)
3. Use mock providers as fallback

### DNS Resolution Failures
**Symptom**: `Failed to resolve 'mock-provider-alpha'`
**Cause**: Docker containers not running
**Solution**: `docker compose up -d`

### Empty Rate Lists
**Normal behavior**: Providers return empty list on any error
**Check logs**: Look for WARN/ERROR messages explaining why
**Fallback**: ProviderAggregationService aggregates from all providers

## Performance Considerations

### WebClient Configuration
- Connection pool: Shared across all providers
- Timeout: 5 seconds per request
- Retry: 3 attempts with exponential backoff

### Caching
- Provider results cached in Redis
- Cache key: `{from}-{to}`
- TTL: Until next scheduled refresh (1 hour)

### Parallel Execution
ProviderAggregationService calls all providers in parallel using virtual threads (Java 21).

## Monitoring & Logging

### Log Levels
- **DEBUG**: Request/response details
- **INFO**: Successful operations
- **WARN**: Provider failures (non-critical)
- **ERROR**: All retries exhausted

### Metrics to Track
- Provider response times
- Success/failure rates per provider
- Cache hit/miss ratio
- Number of rates fetched per provider

## Files in This Package

```
provider/
├── RateProvider.java                      # Interface
├── ProviderAggregationService.java        # Orchestrator
├── ExchangerateHostProvider.java          # External API #1
├── FixerIoProvider.java                   # External API #2
├── MockAlphaProvider.java                 # Docker mock #1
├── MockBetaProvider.java                  # Docker mock #2
├── RandomMockProvider.java                # In-memory mock
└── agents.md                              # This file
```

## Related Files
- Configuration: `src/main/resources/application.yml`
- Tests: `src/test/java/com/example/currency/provider/*Test.java`
- Docker: `docker-compose.yml` (mock-provider-alpha, mock-provider-beta)
- Cache: `src/main/java/com/example/currency/cache/RatesCacheService.java`

## External Documentation
- Exchangerate.host API: https://exchangerate.host/
- Fixer.io API: https://fixer.io/documentation
- Resilience4j: https://resilience4j.readme.io/docs/retry
- WireMock: https://wiremock.org/docs/stubbing/

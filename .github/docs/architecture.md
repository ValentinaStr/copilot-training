# Architecture - Currency Exchange Service

## Overview

Multi-provider rate aggregation system: 2 external APIs + 2 Docker mock services + 1 random fallback → PostgreSQL storage + two-level cache (in-memory + Redis) → REST API with Spring Security role-based access.

## Critical Data Flow

```
Startup → StartupRefreshRunner → ProviderAggregationService.refreshAll()
Hourly → @Scheduled cron → RatesRefreshScheduler → ProviderAggregationService.refreshAll()
   ↓
ProviderAggregationService iterates all enabled providers:
   - ExchangerateHostProvider (external API, enabled by default)
   - FixerIoProvider (external API, disabled by default, requires paid API key)
   - MockAlphaProvider (Docker container, port 8081)
   - MockBetaProvider (Docker container, port 8082)
   - RandomMockProvider (in-memory fallback, always works)
   ↓
Each provider returns List<ExchangeRate> (empty on failure → graceful degradation)
   ↓
Aggregation logic: For each currency pair, select rate with newest collectedAt timestamp
   ↓
ExchangeRateRepository.save() → PostgreSQL (historical audit trail)
   ↓
RatesCacheService.updateIfFresher() → Updates ONLY if new rate is fresher than cached
   ├─ In-Memory ConcurrentHashMap (primary, fast)
   └─ Redis (secondary, distributed, gracefully degrades if unavailable)
```

**Key Understanding**: Cache stores ONLY latest rate per pair; DB has full historical data.

---

## Two-Level Cache Pattern

Unlike typical Spring `@Cacheable`, this uses **manual dual-layer caching**:

```java
// src/main/java/com/example/currency/cache/RatesCacheService.java
public void updateIfFresher(ExchangeRate candidate) {
    // 1. Check in-memory first (ConcurrentHashMap)
    // 2. If fresher, update BOTH in-memory AND Redis
    // 3. Redis failures logged but don't block (graceful degradation)
}

public ExchangeRate get(String base, String target) {
    // 1. Check in-memory first (fast, sub-millisecond)
    // 2. If miss, try Redis (distributed, survives restarts)
    // 3. If Redis has it, warm in-memory cache
    // 4. If both miss, return null (controller queries DB for trends)
}
```

**Why Two Levels?**
- **In-Memory**: Sub-millisecond access for latest rates
- **Redis**: Survives app restarts, distributed across instances
- **Graceful Degradation**: Redis failures don't block service

---

## Provider Pattern

All providers implement `RateProvider` interface:

```java
public interface RateProvider {
    String getName();
    List<ExchangeRate> fetchRates();
}
```

### Auto-Discovery with Conditional Enablement

```java
@Component
@ConditionalOnProperty(prefix = "rates.external.fixer-io", name = "enabled", havingValue = "true")
public class FixerIoProvider implements RateProvider {
    // Implementation
}
```

**Critical**: `ProviderAggregationService` auto-discovers all beans implementing `RateProvider` via constructor injection:

```java
public ProviderAggregationService(List<RateProvider> providers) {
    this.providers = providers;
}
```

**Result**: Add new provider → Spring auto-registers → no aggregation code changes needed.

### Configuration Pattern

```yaml
rates:
  external:
    exchangerate-host:
      enabled: true
      base-url: https://api.exchangerate.host
    fixer-io:
      enabled: false  # Requires paid API key
      base-url: https://api.fixer.io
      api-key: ${FIXER_API_KEY:demo_key}  # Environment variable with fallback
```

---

## WebClient Configuration

### Logging Filter

`LoggingConfig` provides pre-configured `WebClient.Builder` bean with:
- MDC `traceId` propagation
- Request/response logging via `outboundLoggingFilter`
- Duration tracking (`durationMs`)
- Dedicated `OUTBOUND` logger

### Correct Usage Pattern

```java
// ❌ WRONG - bypasses logging filter
WebClient webClient = WebClient.create(baseUrl);

// ✅ CORRECT - uses configured builder
public MyProvider(WebClient.Builder builder, @Value("${rates.external.my.base-url}") String baseUrl) {
    this.webClient = builder.baseUrl(baseUrl).build();
}
```

---

## Exception-Driven Controller Pattern

Controllers **never** return `ResponseEntity<?>` or manually check nulls. Services throw exceptions; `@RestControllerAdvice` handles all error responses.

### Examples

```java
// ❌ WRONG (violates project pattern)
public ResponseEntity<?> convert(...) {
    ExchangeRate rate = service.getLatest(from, to);
    if (rate == null) return ResponseEntity.notFound().build();
    ...
}

// ✅ CORRECT (project pattern)
public ResponseEntity<ConversionResponse> convert(...) {
    ExchangeRate rate = service.getLatest(from, to); // throws RateNotFoundException
    BigDecimal result = amount.multiply(rate.getRate());
    return ResponseEntity.ok(new ConversionResponse(from, to, amount, rate.getRate(), result));
}
```

### Custom Exceptions

All in `com.example.currency.exception`:
- `RateNotFoundException` → 404
- `CurrencyAlreadyExistsException` → 409
- `InvalidPeriodException` → 400
- `InsufficientDataException` → 404

`GlobalExceptionHandler` returns consistent JSON:
```json
{
  "code": "ERROR_CODE",
  "message": "Human-readable message",
  "timestamp": "2025-12-01T10:15:30Z",
  "path": "/api/v1/currencies/exchange-rates"
}
```

---

## Key Files Reference

### Core Components
- **Provider Interface**: `src/main/java/com/example/currency/provider/RateProvider.java`
- **Aggregation Logic**: `src/main/java/com/example/currency/provider/ProviderAggregationService.java`
- **Two-Level Cache**: `src/main/java/com/example/currency/cache/RatesCacheService.java`
- **Exception Handling**: `src/main/java/com/example/currency/exception/GlobalExceptionHandler.java`

### Configuration
- **Security**: `src/main/java/com/example/currency/security/SecurityConfig.java`
- **Logging**: `src/main/java/com/example/currency/config/LoggingConfig.java`
- **Application**: `src/main/resources/application.yml`

### Providers
- **ExchangerateHost**: `src/main/java/com/example/currency/provider/ExchangerateHostProvider.java`
- **FixerIo**: `src/main/java/com/example/currency/provider/FixerIoProvider.java`
- **Random Fallback**: `src/main/java/com/example/currency/provider/RandomMockProvider.java`

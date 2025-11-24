# External API Integrations

This service integrates with **2 external public APIs** for fetching real-time currency exchange rates:

## 1. ExchangeRate.host API

**Provider Class:** `ExchangerateHostProvider`  
**Base URL:** `https://api.exchangerate.host`  
**Status:** ✅ Enabled  
**Authentication:** None (free public API)  

### API Details
- **Endpoint:** `/latest?base={BASE}&symbols={TARGET}`
- **Response Format:** JSON
- **Rate Limits:** No official limits (subject to fair use)
- **Example Request:**
  ```
  GET https://api.exchangerate.host/latest?base=USD&symbols=EUR
  ```
- **Example Response:**
  ```json
  {
    "success": true,
    "base": "USD",
    "date": "2025-11-21",
    "rates": {
      "EUR": 0.95123
    }
  }
  ```

### Configuration
```yaml
rates:
  external:
    exchangerate-host:
      enabled: true  # Set to false to disable
      base-url: https://api.exchangerate.host
```

### Features
- ✅ Resilience4j retry pattern (3 attempts with exponential backoff)
- ✅ Circuit breaker protection
- ✅ 5-second timeout per request
- ✅ Graceful error handling with fallback

---

## 2. Fixer.io API

**Provider Class:** `FixerIoProvider`  
**Base URL:** `https://api.fixer.io`  
**Status:** ✅ Enabled  
**Authentication:** API Key required  

### API Details
- **Endpoint:** `/latest?access_key={API_KEY}&base={BASE}&symbols={TARGETS}`
- **Response Format:** JSON
- **Rate Limits:** Varies by subscription plan (Free: 100 requests/month)
- **Example Request:**
  ```
  GET https://api.fixer.io/latest?access_key=YOUR_API_KEY&base=USD&symbols=EUR,GBP
  ```
- **Example Response:**
  ```json
  {
    "success": true,
    "timestamp": 1700582400,
    "base": "USD",
    "date": "2025-11-21",
    "rates": {
      "EUR": 0.95123,
      "GBP": 0.79456
    }
  }
  ```

### Configuration
```yaml
rates:
  external:
    fixer-io:
      enabled: true  # Set to false to disable
      base-url: https://api.fixer.io
      api-key: ${FIXER_API_KEY:demo-key}  # Use environment variable
```

### API Key Setup
Set the `FIXER_API_KEY` environment variable:

**Linux/macOS:**
```bash
export FIXER_API_KEY=your_actual_api_key
```

**Windows (PowerShell):**
```powershell
$env:FIXER_API_KEY="your_actual_api_key"
```

**Docker Compose:**
```yaml
services:
  app:
    environment:
      - FIXER_API_KEY=your_actual_api_key
```

### Features
- ✅ Resilience4j retry pattern (3 attempts with exponential backoff)
- ✅ Circuit breaker protection
- ✅ 5-second timeout per request
- ✅ Batch request support (multiple currencies in one call)
- ✅ Graceful error handling with fallback

---

## Mock Providers (For Testing)

In addition to real external APIs, the service includes **mock providers** for local development and testing:

### MockAlphaProvider
- **Base URL:** `http://mock-provider-alpha:8081` (Docker) or `http://localhost:8090` (local)
- **Purpose:** Simulates exchange rate provider in Docker network
- **Returns:** Random exchange rates

### MockBetaProvider
- **Base URL:** `http://mock-provider-beta:8082` (Docker) or `http://localhost:8091` (local)
- **Purpose:** Simulates second exchange rate provider in Docker network
- **Returns:** Random exchange rates

### RandomMockProvider
- **Purpose:** In-memory randomizer for testing
- **Returns:** Random rates between 0.5 and 2.0

**Note:** Mock providers are **NOT** external public APIs and are disabled by default in production.

---

## Provider Aggregation

The `ProviderAggregationService` orchestrates all enabled providers:

1. **Fetches rates** from all active providers in parallel
2. **Selects best rates** (most recent, most competitive)
3. **Persists to database** for historical tracking
4. **Caches in Redis** for fast API responses
5. **Handles failures gracefully** (one provider failure doesn't break entire refresh)

### Refresh Schedule
- **On Startup:** Automatic refresh triggered by `StartupRefreshRunner`
- **Hourly:** Scheduled refresh via `@Scheduled` (cron: `0 0 * * * *`)
- **Manual:** Admin endpoint `POST /api/v1/currencies/refresh`

---

## Resilience Configuration

All external providers use **Resilience4j** for fault tolerance:

### Retry Policy
```yaml
resilience4j:
  retry:
    instances:
      exchangeRateProvider:
        max-attempts: 3
        wait-duration: 2s
        enable-exponential-backoff: true
        exponential-backoff-multiplier: 2
```

**Retry Sequence:** 2s → 4s → 8s

### Circuit Breaker
```yaml
resilience4j:
  circuitbreaker:
    instances:
      exchangeRateProvider:
        failure-rate-threshold: 50%
        slow-call-duration-threshold: 4s
        wait-duration-in-open-state: 30s
```

**States:**
- **CLOSED:** Normal operation
- **OPEN:** Circuit broken (30s cooldown)
- **HALF_OPEN:** Testing recovery (3 test calls)

---

## Testing

All providers have comprehensive test coverage:

- **Unit Tests:** `FixerIoProviderTest`, `ExchangerateHostProviderWireMockTest`
- **Integration Tests:** `ExternalProviderWireMockTest`
- **WireMock Stubs:** Simulate external API responses

**Run Tests:**
```bash
mvn test -Dtest=FixerIoProviderTest
mvn test -Dtest=ExchangerateHostProviderWireMockTest
```

---

## Troubleshooting

### Provider Not Fetching Rates

1. **Check if provider is enabled:**
   ```yaml
   rates:
     external:
       exchangerate-host:
         enabled: true  # Must be true
   ```

2. **Check logs for errors:**
   ```bash
   docker compose logs app | grep -i "fixer\|exchangerate"
   ```

3. **Verify network connectivity:**
   ```bash
   curl https://api.exchangerate.host/latest?base=USD&symbols=EUR
   curl https://api.fixer.io/latest?access_key=YOUR_KEY&base=USD&symbols=EUR
   ```

### SSL Certificate Errors

If you see `PKIX path building failed` errors:

**Option 1:** Update JVM certificates
```bash
keytool -import -alias exchangerate-host -file cert.pem -keystore $JAVA_HOME/lib/security/cacerts
```

**Option 2:** Disable SSL verification (⚠️ NOT for production)
```java
WebClient webClient = WebClient.builder()
    .clientConnector(new ReactorClientHttpConnector(
        HttpClient.create().secure(t -> t.sslContext(
            SslContextBuilder.forClient().trustManager(InsecureTrustManagerFactory.INSTANCE)
        ))
    ))
    .build();
```

### Fixer.io API Key Invalid

Error: `{"success": false, "error": {"code": 101, "type": "invalid_access_key"}}`

**Solution:**
1. Register at https://fixer.io/
2. Get API key from dashboard
3. Set environment variable: `export FIXER_API_KEY=your_real_key`
4. Restart application

---

## Production Recommendations

1. **Use paid Fixer.io plan** (free plan: 100 requests/month = ~3 per day)
2. **Monitor rate limits** via Actuator metrics
3. **Set realistic refresh schedule** (hourly = 24 requests/day per provider)
4. **Enable all providers** for redundancy (if one fails, others continue)
5. **Set proper timeouts** (5 seconds recommended)
6. **Monitor circuit breaker state** via `/actuator/metrics`

---

## API Alternatives

If you need additional providers, consider:

- **OpenExchangeRates:** https://openexchangerates.org/
- **CurrencyLayer:** https://currencylayer.com/
- **ExchangeRatesAPI:** https://exchangeratesapi.io/ (successor to Fixer.io)

**Implementation Pattern:**
1. Create new class implementing `RateProvider`
2. Add `@Component` and `@ConditionalOnProperty`
3. Configure in `application.yml`
4. Add tests
5. Deploy

---

## License & Attribution

- **ExchangeRate.host:** Free public API (no attribution required)
- **Fixer.io:** Requires paid subscription for commercial use

**Service Usage:** This service is for educational/internal use. Ensure compliance with provider terms of service.

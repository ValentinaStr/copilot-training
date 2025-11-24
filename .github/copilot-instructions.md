# Copilot Instructions - Currency Exchange Service

## Big Picture: Multi-Provider Rate Aggregation Architecture

This service **aggregates** exchange rates from multiple sources (2 external APIs + 2 Docker mock services + 1 random fallback), stores historical data in PostgreSQL, caches latest rates in a two-level cache (in-memory + Redis), and exposes REST API with Spring Security role-based access.

### Critical Data Flow (Read This First!)
```
Startup → StartupRefreshRunner → ProviderAggregationService.refreshAll()
Hourly → @Scheduled cron → RatesRefreshScheduler → ProviderAggregationService.refreshAll()
   ↓
ProviderAggregationService iterates all enabled providers:
   - ExchangerateHostProvider (external, configurable)
   - FixerIoProvider (external, disabled by default, requires API key)
   - MockAlphaProvider (Docker, port 8081)
   - MockBetaProvider (Docker, port 8082)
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

**Why this matters**: When adding features, understand that cache stores ONLY latest rate per pair, DB has full history.

---

## Project-Specific Patterns (Different from Typical Spring Boot)

### 1. Two-Level Cache Pattern (`RatesCacheService`)
Unlike typical `@Cacheable`, this uses **manual dual-layer caching**:

```java
// src/main/java/com/example/currency/cache/RatesCacheService.java
public void updateIfFresher(ExchangeRate candidate) {
    // 1. Check in-memory first (ConcurrentHashMap)
    // 2. If fresher, update BOTH in-memory AND Redis
    // 3. Redis failures logged but don't block (graceful degradation)
}

public ExchangeRate get(String base, String target) {
    // 1. Check in-memory first (fast)
    // 2. If miss, try Redis (distributed)
    // 3. If Redis has it, warm in-memory cache
    // 4. If both miss, return null (controller queries DB for trends)
}
```

**Why**: Latest rates need sub-millisecond access (in-memory), but also need to survive restarts (Redis). Historical queries go to DB.

### 2. Provider Pattern with Conditional Enablement

All providers implement `RateProvider` interface. Each annotated with `@ConditionalOnProperty`:

```java
@Component
@ConditionalOnProperty(prefix = "rates.external.fixer-io", name = "enabled", havingValue = "true")
public class FixerIoProvider implements RateProvider { ... }
```

**Critical**: `ProviderAggregationService` auto-discovers all beans implementing `RateProvider` via constructor injection `List<RateProvider> providers`. Add new provider → Spring auto-registers → no code changes needed in aggregation service.

**Configuration pattern** (`application.yml`):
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

### 3. WebClient Reuse with Logging Filter

**Do NOT** create `WebClient` instances directly. Always inject `WebClient.Builder`:

```java
// ❌ WRONG
WebClient webClient = WebClient.create(baseUrl);

// ✅ CORRECT
public MyProvider(WebClient.Builder builder, @Value("${rates.external.my.base-url}") String baseUrl) {
    this.webClient = builder.baseUrl(baseUrl).build();
}
```

**Why**: `LoggingConfig` provides pre-configured `WebClient.Builder` bean with `outboundLoggingFilter` that logs all HTTP calls with `durationMs`, `traceId`, and `OUTBOUND` logger name. Reusing it maintains observability.

### 4. Exception-Driven Controller Pattern

**Rule**: Controllers NEVER return `ResponseEntity<?>` or manually check nulls. Services throw exceptions, `@RestControllerAdvice` handles all error responses.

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

**Custom Exceptions** (all in `com.example.currency.exception`):
- `RateNotFoundException` → 404
- `CurrencyAlreadyExistsException` → 409
- `InvalidPeriodException` → 400
- `InsufficientDataException` → 404

`GlobalExceptionHandler` returns: `{"code": "ERROR_CODE", "message": "...", "timestamp": "...", "path": "..."}`

## Code Style & Best Practices

### Java Conventions
- Use **Java 21** features (Records for DTOs, Pattern Matching, Text Blocks)
- Follow **camelCase** for variables/methods, **PascalCase** for classes
- Line length max **140 characters** (Checkstyle enforced)
- Always use **curly braces** for if/else/for/while statements
- Remove **unused imports** (Checkstyle enforced)

### Spring Boot Patterns
- **Constructor injection** (avoid `@Autowired` on fields) - enables immutability, easier testing
- Apply `@Service`, `@Repository`, `@RestController` stereotypes correctly
- Leverage `@ConfigurationProperties` for type-safe configuration
- Prefer `Optional<T>` for nullable returns OR throw exceptions (see Exception Handling)

### Lombok Usage
- `@Data` for DTOs (getters, setters, toString, equals, hashCode)
- `@AllArgsConstructor` + `@NoArgsConstructor` for JPA entities
- `@Builder` for complex object construction
- Logging: Use `LoggerFactory.getLogger()` (existing pattern in codebase)

### Stream API & Functional Programming
- Use `Stream API` for collections processing
- Prefer `map()`, `filter()`, `collect()` over loops
- Use method references (`::`) when possible
- Apply `Optional.map()`, `Optional.orElseThrow()` for null safety

---

## Development Workflows (Commands You Need)

### Running Locally (Two Options)

**Option A: Docker Compose (Full Stack)**
```powershell
docker compose up -d --build  # Starts 5 containers: app, postgres, redis, mock-alpha, mock-beta
docker compose logs -f app    # View app logs
docker compose down           # Stop all
```

**Option B: Local App + Docker Dependencies**
```powershell
docker compose up -d postgres redis mock-provider-alpha mock-provider-beta  # Just deps
mvn spring-boot:run  # Run app locally on port 8080
```

**Access Points**:
- Swagger UI: http://localhost:8080/swagger-ui/index.html (click "Authorize" → Basic Auth: `admin/password`)
- Health: http://localhost:8080/actuator/health

### Testing Workflow (CRITICAL - Run After Every Change)

```powershell
# Quick feedback (unit tests only, ~5 seconds)
mvn test

# Quality gates WITHOUT mutation testing (tests + Checkstyle + PMD + Jacoco)
mvn verify

# Full quality gates WITH mutation testing (~2-3 minutes)
mvn verify -Pquality-gates
```

**Build Enforcement**: Jacoco ≥80% coverage enforced at `mvn verify` phase. Build FAILS if coverage drops below threshold.

**Quality Reports**:
- Coverage: `target/site/jacoco/index.html`
- Mutation: `target/pit-reports/index.html`
- Checkstyle: `target/checkstyle-result.xml`

### Debugging Common Issues

**Port 8080 Conflict**:
```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen  # Find culprit
docker ps  # Check if old container running
docker stop <container-id>
```

**Mock Providers Not Resolving** (DNS errors like "Failed to resolve 'mock-provider-alpha'"):
```powershell
# Start mock containers BEFORE app
docker compose up -d mock-provider-alpha mock-provider-beta
mvn spring-boot:run
```

**SSL Handshake Errors** (ExchangerateHostProvider, FixerIoProvider):
- Non-blocking warnings - providers return empty list, RandomMockProvider provides fallback
- Fix: Add certificates to Java truststore OR rely on mock providers in dev

---

## Database & Migrations (Liquibase Workflow)

### Schema Location
`src/main/resources/db/changelog/master.xml` (XML format chosen, though YAML allowed)

**9 ChangeSets**:
1. `currencies` table
2. `exchange_rates` table (with composite index on `base_currency, target_currency, collected_at`)
3. `roles` table
4. `users` table
5. `user_roles` junction table
6. Seed 3 roles (USER, PREMIUM_USER, ADMIN)
7. Seed 3 users (admin, premium, user) with BCrypt passwords
8. Map users to roles
9. Seed 2 currencies (USD, EUR)

**Critical Rule**: NEVER modify existing changeSets. Always create new ones:
```xml
<changeSet id="010-add-new-column" author="yourname">
    <addColumn tableName="exchange_rates">
        <column name="new_column" type="VARCHAR(50)"/>
    </addColumn>
</changeSet>
```

---

## Security Configuration

### Role-Based Endpoint Access
| Endpoint | Method | Roles | Purpose |
|----------|--------|-------|---------|
| `/api/v1/currencies` | GET | USER, PREMIUM_USER, ADMIN | List currencies |
| `/api/v1/currencies` | POST | ADMIN | Add currency |
| `/api/v1/currencies/exchange-rates` | GET | USER, PREMIUM_USER, ADMIN | Convert amounts |
| `/api/v1/currencies/refresh` | POST | ADMIN | Manual refresh |
| `/api/v1/currencies/trends` | GET | PREMIUM_USER, ADMIN | Trend analysis |

**Test Credentials** (seeded in Liquibase):
- `admin` / `password` (ADMIN)
- `premium` / `password` (PREMIUM_USER)
- `user` / `password` (USER)

**Secret Management Pattern**: Environment variables with fallbacks
```yaml
api-key: ${FIXER_API_KEY:demo_key}
```

**NEVER commit**:
- API keys
- Passwords (use BCrypt hashes in migrations)
- Database credentials in production

---

## Testing Strategy (Project-Specific Approaches)

### 1. Unit Tests
- Use **JUnit 5** (`@Test`, `@BeforeEach`, `@AfterEach`)
- Mock dependencies with `@Mock`, `@InjectMocks` (Mockito)
- Test business logic in isolation
- Aim for **≥80% code coverage** (enforced by Jacoco)

### 2. Integration Tests with TestContainers
**Pattern**: `@SpringBootTest` + PostgreSQL TestContainer

```java
@Container
static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
    .withDatabaseName("currency_test");

@DynamicPropertySource
static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
}
```

- Use `@Transactional` to rollback test data
- Test end-to-end workflows with real DB (Liquibase migrations, repository queries)

### 3. WireMock for External Providers
**Example**: `FixerIoProviderWireMockTest` (10 tests covering happy path, error responses, partial data)

```java
@BeforeEach
void setup() {
    wireMock.stubFor(get(urlPathEqualTo("/latest"))
        .willReturn(aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"success\":true,\"rates\":{\"EUR\":0.85}}")));
}
```

- Create WireMock stubs for external APIs
- Test error scenarios (404, 500, timeouts)
- **Why WireMock**: Tests HTTP integration without hitting real APIs (fast, deterministic, offline)

### 4. @WebMvcTest for Controller Validation
**Purpose**: Test `@Valid` annotations, security constraints, HTTP mapping

```java
@WebMvcTest(CurrencyController.class)
@Import(SecurityConfig.class)
class CurrencyControllerWebMvcTest {
    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRejectInvalidCurrencyCode() {
        mockMvc.perform(post("/api/v1/currencies?currency=TOOLONG"))
            .andExpect(status().isBadRequest());
    }
}
```

### 5. RatesCacheServiceTest Pattern
**Critical**: Tests complex freshness logic without Redis running (mocked `RedisTemplate`)

```java
@MockitoSettings(strictness = Strictness.LENIENT)  // Required for flexible mocking
```

**Covers**:
- Freshness comparison (`collectedAt` timestamps)
- Two-level cache behavior (in-memory + Redis)
- Graceful degradation when Redis throws exceptions

---

## Code Quality Tools

### Static Analysis Priority
1. **Primary**: Checkstyle + PMD (configured in project)
2. **Secondary**: SonarQube/SonarLint (optional, if team decides)
3. **Fallback**: IDE warnings and error detection

### Checkstyle
- Configuration: `checkstyle.xml`
- Run: `mvn checkstyle:check`
- Fix violations before committing
- Key rules: LineLength (140), NeedBraces, UnusedImports

### PMD
- Static code analysis for bugs and code smells
- Run: `mvn pmd:check`
- Expected: 29 processing errors for Java 21 Records (PMD limitation)

### Common Bug Patterns to Avoid
- **Resource leaks**: Always use try-with-resources for streams, files, sockets
- **Equality checks**: Use `.equals()` or `Objects.equals()` for objects, not `==`
- **Redundant casts**: Remove unnecessary casts, use proper generics
- **Dead code**: Remove unused variables, methods, imports immediately

### Common Code Smells to Fix
- **Too many parameters**: Use builder pattern or value objects (5+ params)
- **Long methods**: Extract helper methods, keep methods focused
- **Cognitive complexity**: Reduce nested ifs, use Strategy/Polymorphism
- **Magic numbers**: Extract to named constants (e.g., `MAX_RETRIES = 3`)
- **Duplicated literals**: Use constants or enums for repeated strings/numbers

### PIT Mutation Testing
- Measures test effectiveness by mutating code
- Run: `mvn org.pitest:pitest-maven:mutationCoverage`
- Target: **70%+ mutation coverage**

### Jacoco
- Code coverage reports
- Run: `mvn verify` (generates `target/site/jacoco/index.html`)
- ≥80% coverage enforced at build time (fails if below threshold)

---

## API Documentation & Swagger

### Swagger/OpenAPI
- Use `springdoc-openapi-starter-webmvc-ui`
- Annotate controllers with `@Operation`, `@ApiResponse`
- Configure security schemes in `OpenApiConfig`
- Access Swagger UI at `/swagger-ui/index.html`

### API Design
- RESTful endpoints: `/api/v1/{resource}`
- Use proper HTTP methods: GET, POST, PUT, DELETE
- Return appropriate status codes: 200, 201, 400, 404, 500
- Apply DTOs for request/response bodies

---

## Common Patterns

### Scheduled Tasks
- Use `@Scheduled` for periodic tasks
- Configure thread pool for async execution
- Use cron expressions or fixed rates
- Example: `RatesRefreshScheduler` refreshes exchange rates every hour

### Validation
- Apply `@Valid` on controller method parameters
- Use `@NotNull`, `@NotEmpty`, `@NotBlank` on fields
- Create custom validators with `@Constraint`
- Return 400 Bad Request for validation errors

---

## Development Workflow

1. **Write failing test first** (TDD approach)
2. **Implement minimal code** to pass the test
3. **Refactor** for clarity and performance
4. **Run tests after every non-trivial change**: `mvn test` (DO NOT skip)
5. **Run quality gates before commit**: `mvn verify -Pquality-gates`
   - Includes: tests, Checkstyle, PMD, Jacoco, PIT mutation testing
   - Quick check without PIT: `mvn verify`
6. **Fix Checkstyle/PMD violations** immediately before commit
7. **Re-run tests** if any refactor or merge occurred
8. **Commit with descriptive messages** (imperative mood)
9. **Push to repository** only when tests + quality gates green

## Quality Gates & Reports

**Run all checks:**
```bash
mvn verify -Pquality-gates  # Full gate: tests + Checkstyle + PMD + Jacoco + PIT
mvn verify                  # Quick: tests + Checkstyle + PMD + Jacoco (no PIT)
```

**Quality metrics:**
- Jacoco Coverage: ≥80% (enforced at build time)
- PIT Mutation Score: ≥70% threshold
- Checkstyle: 0 violations ✅
- PMD: BUILD SUCCESS ✅

**Reports location:**
- `target/site/jacoco/index.html` - Code coverage
- `target/pit-reports/index.html` - Mutation testing
- `target/checkstyle-result.xml` - Style violations
- `target/pmd.xml` - Static analysis

## Code Review Checklist (Project-Specific)
- [ ] New provider uses `WebClient.Builder` bean (not `WebClient.create()`)
- [ ] Provider has `@ConditionalOnProperty` with `enabled` config
- [ ] Controller throws exceptions (no `ResponseEntity<?>` or manual null checks)
- [ ] Service methods use `Optional` for nullable returns OR throw exceptions
- [ ] Test coverage ≥80% maintained (`mvn verify` enforces)
- [ ] WireMock tests for new external integrations
- [ ] Liquibase migration for schema changes (never modify existing changeSets)
- [ ] Secrets use `${ENV_VAR:default}` pattern
- [ ] Checkstyle/PMD violations fixed
- [ ] Swagger annotations on new endpoints (`@Operation`, `@ApiResponse`)

---

## Key Files to Reference

### Architecture Examples
- **Provider Pattern**: `src/main/java/com/example/currency/provider/RateProvider.java` (interface) + `ExchangerateHostProvider.java` (implementation)
- **Aggregation Logic**: `src/main/java/com/example/currency/provider/ProviderAggregationService.java`
- **Two-Level Cache**: `src/main/java/com/example/currency/cache/RatesCacheService.java`
- **Exception Handling**: `src/main/java/com/example/currency/exception/GlobalExceptionHandler.java`

### Configuration
- **Security**: `src/main/java/com/example/currency/security/SecurityConfig.java`
- **Logging**: `src/main/java/com/example/currency/config/LoggingConfig.java` (MDC traceId, outbound filter)
- **Application Config**: `src/main/resources/application.yml`

### Testing Patterns
- **WireMock**: `src/test/java/com/example/currency/provider/FixerIoProviderWireMockTest.java`
- **Controller Validation**: `src/test/java/com/example/currency/api/CurrencyControllerWebMvcTest.java`
- **Cache Testing**: `src/test/java/com/example/currency/cache/RatesCacheServiceTest.java`

---

## Logging Guidelines
- Use structured JSON logging (Logback + logstash encoder) with `traceId` in MDC.
- Logger names: class logger for business logic; external HTTP calls use `OUTBOUND` logger.
- Levels: DEBUG (diagnostics), INFO (business events), WARN (degradation), ERROR (failures). Avoid TRACE in production.
- Mask sensitive values (passwords, tokens) before logging; never log credentials.
- Include `durationMs` for all outbound HTTP calls.
- For errors include exception class + message. Stacktrace only when not gracefully handled.

## Observability & Metrics
- Expose Actuator endpoints: `health`, `metrics`, `prometheus`.
- Custom timers: refresh duration, external provider latency.
- Counters: provider errors, refresh failures. Gauge: cache hit ratio.
- Consider OpenTelemetry traces if service becomes distributed.

## Security Scanning
- Integrate Dependabot/Snyk for continuous CVE monitoring.
- Treat HIGH / CRITICAL CVEs as release blockers.

## Branching & Git Conventions
- Branches: `main` (stable), `feature/<scope>` for new work, `hotfix/<issue>` for urgent fixes.
- Commit format: `<type>: <imperative summary>` where `type` ∈ {feat, fix, refactor, docs, test, chore}.
- Commit body (optional): rationale + notable design choices.
- Squash trivial fix commits before merge to keep history clean.
- Rebase feature branch on latest `main` before opening PR.

## Commit Quality Gate
- Before commit: `mvn test && mvn checkstyle:check && mvn pmd:check` must pass.
- PIT mutation coverage ≥ threshold (currently 70%, actual ~88%).
- No leftover TODO or debug logs.

## Performance Considerations
- Avoid blocking calls in reactive WebClient flows.
- Reuse configured `WebClient.Builder` bean (with logging filter) instead of creating new instances.
- Consider batching DB writes if refresh volume increases.

## Enhancements Roadmap (Optional)
- Add request rate limiting for public endpoints.
- Implement ETag for currency list caching.

## Resources
- Spring Boot Docs: https://spring.io/projects/spring-boot
- Liquibase: https://www.liquibase.org/
- TestContainers: https://www.testcontainers.org/
- WireMock: https://wiremock.org/
- Project README: `README.md` (quick start, API endpoints)
- Task Requirements: `docs/Task.txt` (original specifications)


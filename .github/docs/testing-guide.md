# Testing Guide - Currency Exchange Service

## Testing Strategy

### 1. Unit Tests

**Framework**: JUnit 5 + Mockito

**Approach**:
- Test business logic in isolation
- Mock all dependencies with `@Mock`, `@InjectMocks`
- Aim for ≥80% code coverage (enforced by Jacoco)

**Example**:
```java
@ExtendWith(MockitoExtension.class)
class CurrencyServiceTest {
    @Mock
    private CurrencyRepository repository;
    
    @InjectMocks
    private CurrencyService service;
    
    @Test
    void shouldReturnCurrencies() {
        when(repository.findAll()).thenReturn(List.of(new Currency("USD")));
        List<Currency> result = service.getAllCurrencies();
        assertThat(result).hasSize(1);
    }
}
```

---

### 2. Integration Tests with TestContainers

**Pattern**: `@SpringBootTest` + PostgreSQL TestContainer

**Purpose**: Test end-to-end workflows with real database (Liquibase migrations, repository queries)

**Setup**:
```java
@SpringBootTest
@Testcontainers
class CurrencyControllerIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
        .withDatabaseName("currency_test");
    
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    
    @Autowired
    private TestRestTemplate restTemplate;
    
    @Test
    @Transactional  // Rollback test data
    void shouldCreateCurrency() {
        ResponseEntity<Currency> response = restTemplate
            .withBasicAuth("admin", "password")
            .postForEntity("/api/v1/currencies?currency=GBP", null, Currency.class);
        
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }
}
```

**Key Points**:
- TestContainer provides real PostgreSQL instance
- `@Transactional` rolls back data after each test
- Tests run Liquibase migrations automatically

---

### 3. WireMock for External Providers

**Purpose**: Test HTTP integration without hitting real APIs (fast, deterministic, offline)

**Example**: `FixerIoProviderWireMockTest`

```java
@SpringBootTest
@AutoConfigureWireMock(port = 0)
class FixerIoProviderWireMockTest {
    
    @Autowired
    private FixerIoProvider provider;
    
    @BeforeEach
    void setup() {
        wireMock.stubFor(get(urlPathEqualTo("/latest"))
            .willReturn(aResponse()
                .withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("""
                    {
                        "success": true,
                        "base": "USD",
                        "rates": {
                            "EUR": 0.85,
                            "GBP": 0.73
                        }
                    }
                    """)));
    }
    
    @Test
    void shouldFetchRatesSuccessfully() {
        List<ExchangeRate> rates = provider.fetchRates();
        assertThat(rates).hasSize(2);
    }
    
    @Test
    void shouldHandleApiError() {
        wireMock.stubFor(get(urlPathEqualTo("/latest"))
            .willReturn(aResponse().withStatus(500)));
        
        List<ExchangeRate> rates = provider.fetchRates();
        assertThat(rates).isEmpty();  // Graceful degradation
    }
}
```

**Coverage**: Happy path, error responses (404, 500), timeouts, partial data

---

### 4. @WebMvcTest for Controller Validation

**Purpose**: Test `@Valid` annotations, security constraints, HTTP mapping (lightweight, no full context)

```java
@WebMvcTest(CurrencyController.class)
@Import(SecurityConfig.class)
class CurrencyControllerWebMvcTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private CurrencyService currencyService;
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRejectInvalidCurrencyCode() throws Exception {
        mockMvc.perform(post("/api/v1/currencies?currency=TOOLONG"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
    
    @Test
    @WithMockUser(roles = "USER")
    void shouldForbidNonAdminFromCreatingCurrency() throws Exception {
        mockMvc.perform(post("/api/v1/currencies?currency=GBP"))
            .andExpect(status().isForbidden());
    }
}
```

**Benefits**:
- Fast (loads only web layer)
- Tests validation annotations (`@Size`, `@NotNull`)
- Verifies security configuration

---

### 5. Cache Testing Pattern

**Example**: `RatesCacheServiceTest`

**Challenge**: Test complex freshness logic without Redis running

**Solution**: Mock `RedisTemplate`

```java
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)  // Required for flexible mocking
class RatesCacheServiceTest {
    
    @Mock
    private RedisTemplate<String, ExchangeRate> redisTemplate;
    
    @Mock
    private ValueOperations<String, ExchangeRate> valueOps;
    
    @InjectMocks
    private RatesCacheService cacheService;
    
    @BeforeEach
    void setup() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
    }
    
    @Test
    void shouldUpdateInMemoryIfFresher() {
        ExchangeRate old = new ExchangeRate("USD", "EUR", 0.85, Instant.now().minusSeconds(60));
        ExchangeRate fresh = new ExchangeRate("USD", "EUR", 0.86, Instant.now());
        
        cacheService.updateIfFresher(old);
        cacheService.updateIfFresher(fresh);
        
        ExchangeRate result = cacheService.get("USD", "EUR");
        assertThat(result.getRate()).isEqualByComparingTo("0.86");
    }
    
    @Test
    void shouldGracefullyHandleRedisFailure() {
        doThrow(new RuntimeException("Redis down")).when(valueOps).set(anyString(), any());
        
        ExchangeRate rate = new ExchangeRate("USD", "EUR", 0.85, Instant.now());
        
        // Should not throw exception
        assertDoesNotThrow(() -> cacheService.updateIfFresher(rate));
        
        // In-memory cache should still work
        ExchangeRate result = cacheService.get("USD", "EUR");
        assertThat(result).isNotNull();
    }
}
```

**Coverage**:
- Freshness comparison (`collectedAt` timestamps)
- Two-level cache behavior (in-memory + Redis)
- Graceful degradation when Redis throws exceptions

---

## Test Execution

### Commands

```powershell
# Unit tests only (~5 seconds)
mvn test

# Quick quality gate (tests + Checkstyle + PMD + Jacoco, no PIT)
mvn verify

# Full quality gate WITH mutation testing (~2-3 minutes)
mvn verify -Pquality-gates
```

### Reports

- **Coverage**: `target/site/jacoco/index.html`
- **Mutation**: `target/pit-reports/index.html`
- **Surefire**: `target/surefire-reports/`

---

## Quality Metrics

### Jacoco Coverage
- **Threshold**: ≥80%
- **Enforcement**: Build FAILS if coverage drops below 80%
- **Run**: `mvn verify` (auto-generates report)

### PIT Mutation Testing
- **Threshold**: ≥70%
- **Current**: ~88%
- **Run**: `mvn verify -Pquality-gates`

### Expected Behavior
- All tests must pass
- No Checkstyle violations
- PMD: BUILD SUCCESS (29 Java 21 Record warnings expected)

---

## Best Practices

### Test Naming
```java
// ✅ GOOD - describes behavior
@Test
void shouldReturnEmptyListWhenNoRatesAvailable() { }

// ❌ BAD - unclear intent
@Test
void testGetRates() { }
```

### Arrange-Act-Assert Pattern
```java
@Test
void shouldCalculateCorrectConversion() {
    // Arrange
    ExchangeRate rate = new ExchangeRate("USD", "EUR", new BigDecimal("0.85"), Instant.now());
    BigDecimal amount = new BigDecimal("100");
    
    // Act
    BigDecimal result = amount.multiply(rate.getRate());
    
    // Assert
    assertThat(result).isEqualByComparingTo("85.00");
}
```

### Mock Only External Dependencies
- ✅ Mock: Repositories, external APIs, Redis
- ❌ Don't Mock: Domain objects, DTOs, utilities

### One Assertion Per Test (When Practical)
```java
// ✅ GOOD - focused test
@Test
void shouldReturnCorrectCurrencyCode() {
    Currency currency = new Currency("USD");
    assertThat(currency.getCode()).isEqualTo("USD");
}

// ⚠️ ACCEPTABLE - related assertions
@Test
void shouldCreateValidExchangeRate() {
    ExchangeRate rate = new ExchangeRate("USD", "EUR", 0.85, Instant.now());
    assertThat(rate.getBaseCurrency()).isEqualTo("USD");
    assertThat(rate.getTargetCurrency()).isEqualTo("EUR");
    assertThat(rate.getRate()).isEqualByComparingTo("0.85");
}
```

---

## Key Test Files

- **WireMock Examples**: `src/test/java/com/example/currency/provider/FixerIoProviderWireMockTest.java`
- **Controller Validation**: `src/test/java/com/example/currency/api/CurrencyControllerWebMvcTest.java`
- **Cache Testing**: `src/test/java/com/example/currency/cache/RatesCacheServiceTest.java`
- **Integration Tests**: `src/test/java/com/example/currency/api/CurrencyControllerIntegrationTest.java`

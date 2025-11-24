# Test Suite - Agent Guide

## Purpose
Comprehensive test coverage for Currency Exchange Service using JUnit 5, Spring Test, TestContainers, and WireMock.

## Test Statistics
- **Total Tests**: 157
- **Success Rate**: 100% (0 failures, 0 errors)
- **Code Coverage**: 84% (Jacoco)
- **Mutation Coverage**: 88% (PIT)

## Test Categories

### 1. Unit Tests (Fast, Isolated)
**Location**: Alongside source files in `test/` mirror structure
**Purpose**: Test individual classes in isolation with mocked dependencies
**Framework**: JUnit 5 + Mockito

**Examples**:
- `CurrencyServiceTest` - Business logic validation
- `FixerIoProviderTest` - Provider logic without HTTP
- `PeriodParserTest` - Pure utility function testing

### 2. Integration Tests (Full Context)
**Annotation**: `@SpringBootTest`
**Purpose**: Test complete request-response cycle
**Database**: TestContainers PostgreSQL

**Examples**:
- `RoleBasedSecurityTest` - Security rules validation
- `SecurityConfigTest` - Full security context testing

### 3. Controller Tests (MVC Layer)
**Annotation**: `@WebMvcTest`
**Purpose**: Test MVC layer, validation, request mapping
**No Database**: Services are mocked

**Examples**:
- `CurrencyControllerValidationTest` - @Valid annotation testing
- `RefreshControllerTest` - Endpoint behavior

### 4. WireMock Tests (HTTP Integration)
**Purpose**: Test HTTP client code with mocked external APIs
**No Network**: WireMock server provides responses

**Examples**:
- `FixerIoProviderWireMockTest` (10 tests)
- `ExchangerateHostProviderWireMockTest` (5 tests)
- `MockAlphaProviderWireMockTest` (2 tests)

### 5. Repository Tests (Data Access)
**Annotation**: `@DataJpaTest`
**Purpose**: Test Spring Data JPA repositories
**Database**: H2 in-memory or TestContainers

## Test Structure by Package

```
test/java/com/example/currency/
├── api/
│   ├── CurrencyControllerTest.java                    # @WebMvcTest
│   ├── CurrencyControllerValidationTest.java          # Validation
│   ├── RefreshControllerTest.java
│   ├── TrendControllerTest.java
│   └── rates/
│       └── ExchangeRateControllerTest.java
├── provider/
│   ├── ExchangerateHostProviderTest.java              # Unit
│   ├── ExchangerateHostProviderWireMockTest.java      # WireMock
│   ├── FixerIoProviderTest.java                       # Unit
│   ├── FixerIoProviderWireMockTest.java               # WireMock (10 tests)
│   ├── MockAlphaProviderWireMockTest.java             # WireMock
│   └── ProviderAggregationServiceTest.java
├── security/
│   ├── RoleBasedSecurityTest.java                     # Integration (18 tests)
│   ├── RoleTest.java
│   ├── SecurityConfigTest.java                        # Full context
│   ├── UserTest.java
│   └── UserDetailsServiceTest.java
├── service/
│   └── CurrencyServiceTest.java
└── trend/
    └── PeriodParserTest.java                          # Pure unit (24 tests)
```

## Testing Patterns

### Unit Test Template
```java
@ExtendWith(MockitoExtension.class)
class YourServiceTest {
    
    @Mock
    private YourRepository repository;
    
    @InjectMocks
    private YourService service;
    
    @Test
    void shouldDoSomething() {
        // Given
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        
        // When
        YourDto result = service.doSomething(1L);
        
        // Then
        assertThat(result).isNotNull();
        verify(repository).findById(1L);
    }
}
```

### @WebMvcTest Template
```java
@WebMvcTest(YourController.class)
class YourControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private YourService service;
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldHandleRequest() throws Exception {
        when(service.getData()).thenReturn(data);
        
        mockMvc.perform(get("/api/v1/your-endpoint"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.field").value("expected"));
    }
}
```

### WireMock Test Template
```java
@WireMockTest
class YourProviderWireMockTest {
    
    private WireMockServer wireMock;
    private YourProvider provider;
    
    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(8092);
        wireMock.start();
        WireMock.configureFor("localhost", 8092);
        
        provider = new YourProvider("http://localhost:8092", "api-key");
    }
    
    @AfterEach
    void tearDown() {
        wireMock.stop();
    }
    
    @Test
    void shouldFetchDataSuccessfully() {
        // Stub HTTP response
        stubFor(get(urlPathEqualTo("/endpoint"))
            .willReturn(aResponse()
                .withStatus(200)
                .withBody("{\"data\":\"value\"}")));
        
        // Call provider
        List<Result> results = provider.fetchData();
        
        // Verify
        assertThat(results).hasSize(1);
    }
}
```

### Integration Test Template
```java
@SpringBootTest
@AutoConfigureMockMvc
class YourIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private YourRepository repository;
    
    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldPersistData() throws Exception {
        mockMvc.perform(post("/api/v1/resource")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"field\":\"value\"}")
                .with(csrf()))
            .andExpect(status().isCreated());
        
        assertThat(repository.count()).isEqualTo(1);
    }
}
```

## TestContainers Usage

### PostgreSQL Container
```java
@SpringBootTest
@Testcontainers
class DatabaseIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
        .withDatabaseName("testdb")
        .withUsername("test")
        .withPassword("test");
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
```

## Test Configuration

### application-test.yml
```yaml
# Disable external providers in tests
rates:
  external:
    exchangerate-host:
      enabled: false
    fixer-io:
      enabled: false

# Use H2 for faster tests (or TestContainers)
spring:
  datasource:
    url: jdbc:h2:mem:testdb
  jpa:
    hibernate:
      ddl-auto: create-drop
```

## Running Tests

### All Tests
```bash
mvn test
```

### Specific Test Class
```bash
mvn test -Dtest=FixerIoProviderWireMockTest
```

### Specific Test Method
```bash
mvn test -Dtest=FixerIoProviderWireMockTest#shouldFetchRatesSuccessfully
```

### With Coverage
```bash
mvn verify
# Report: target/site/jacoco/index.html
```

### Mutation Testing
```bash
mvn org.pitest:pitest-maven:mutationCoverage
# Report: target/pit-reports/index.html
```

### Skip Tests (Build Only)
```bash
mvn clean package -DskipTests
```

## Test Coverage Goals

### Coverage Targets
- **Overall**: 80%+ (Currently: 84%)
- **Controllers**: 90%+ (Currently: 95%)
- **Services**: 80%+ (Currently: 78%)
- **Providers**: 85%+ (Currently: 88%)

### Coverage by Package
| Package | Current | Target |
|---------|---------|--------|
| provider | 88% | 85% ✅ |
| security | 90% | 90% ✅ |
| api | 95% | 90% ✅ |
| trend | 100% | 80% ✅ |
| domain | 90% | 80% ✅ |
| service | 78% | 80% ⚠️ |
| cache | 43% | 60% ⚠️ |

## Common Test Utilities

### AssertJ for Fluent Assertions
```java
assertThat(result)
    .isNotNull()
    .hasSize(2)
    .extracting("code")
    .containsExactly("USD", "EUR");
```

### MockMvc JSON Assertions
```java
mockMvc.perform(get("/api/v1/currencies"))
    .andExpect(jsonPath("$").isArray())
    .andExpect(jsonPath("$[0].code").value("USD"))
    .andExpect(jsonPath("$[0].name").exists());
```

### Security Test Annotations
```java
@WithMockUser(username = "admin", roles = {"ADMIN"})
@WithMockUser(username = "premium", roles = {"PREMIUM_USER"})
@WithMockUser(username = "user", roles = {"USER"})
@WithAnonymousUser
```

## Debugging Test Failures

### Enable Debug Logging
```yaml
logging:
  level:
    com.example.currency: DEBUG
    org.springframework.test: DEBUG
```

### Print Test Output
```bash
mvn test -X  # Maven debug mode
```

### Run Single Test in IDE
- IntelliJ: Right-click test method → Run
- VS Code: Click "Run Test" CodeLens above method

## Test Data Management

### Use @BeforeEach for Setup
```java
@BeforeEach
void setUp() {
    testEntity = new Currency();
    testEntity.setCode("USD");
    testEntity.setName("US Dollar");
}
```

## Best Practices

### ✅ DO
- Test one thing per test method
- Use descriptive test names (`shouldReturnEmptyListWhenNoCurrencies`)
- Mock external dependencies
- Use AssertJ for fluent assertions
- Test both success and error paths
- Cover edge cases (empty lists, nulls, invalid inputs)

### ❌ DON'T
- Test Spring Framework code (trust the framework)
- Write tests that depend on external services
- Use hardcoded IDs (use generated ones)
- Test getters/setters (unless business logic involved)
- Ignore test failures ("it works on my machine")
- Write flaky tests (non-deterministic)

## WireMock Test Scenarios

### Essential Scenarios to Cover
1. ✅ **Success**: Valid response with expected data
2. ✅ **Error Responses**: 4xx, 5xx status codes
3. ✅ **Malformed Data**: Invalid JSON, missing fields
4. ✅ **Partial Data**: Some fields present, some missing
5. ✅ **Network Issues**: Timeouts, connection refused
6. ✅ **Authentication**: Invalid API keys, expired tokens
7. ✅ **Edge Cases**: Empty responses, very large responses

## Quality Gates

### Pre-Commit Checks
```bash
mvn test                    # All tests pass
mvn checkstyle:check       # 0 violations
mvn pmd:check              # No critical issues
```

### CI/CD Pipeline
```bash
mvn verify -Pquality-gates  # Full gate
# Includes: tests + Checkstyle + PMD + Jacoco + PIT
```

## Test Report Locations

```
target/
├── surefire-reports/              # Test results (XML)
├── site/
│   ├── jacoco/
│   │   └── index.html            # Code coverage
│   └── checkstyle.html           # Style violations
├── pit-reports/
│   └── index.html                # Mutation testing
└── pmd.xml                       # Static analysis
```

## Related Files
- Test Config: `src/test/resources/application-test.yml`
- POM Config: `pom.xml` (surefire, jacoco, pit plugins)
- Quality Gate Profile: `pom.xml` (quality-gates profile)

## External Documentation
- JUnit 5: https://junit.org/junit5/docs/current/user-guide/
- Mockito: https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html
- AssertJ: https://assertj.github.io/doc/
- Spring Test: https://docs.spring.io/spring-framework/reference/testing.html
- TestContainers: https://www.testcontainers.org/
- WireMock: https://wiremock.org/docs/

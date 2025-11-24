# API Package - Agent Guide

## Purpose
REST API controllers exposing currency exchange functionality via HTTP endpoints.

## Package Structure
```
api/
├── CurrencyController.java          # Currency CRUD operations
├── RefreshController.java           # Manual rate refresh trigger
├── TrendController.java             # Historical trend analysis
├── rates/
│   └── ExchangeRateController.java  # Currency conversion
└── dto/
    ├── ConversionResponse.java      # Response model (Java Record)
    └── TrendResponse.java           # Response model (Java Record)
```

## REST Endpoints Overview

### 1. Currency Management
**Controller**: `CurrencyController`
**Base Path**: `/api/v1/currencies`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/v1/currencies` | USER, PREMIUM_USER, ADMIN | List all currencies |
| POST | `/api/v1/currencies?currency=USD` | ADMIN | Add new currency |

### 2. Exchange Rate Conversion
**Controller**: `ExchangeRateController`
**Base Path**: `/api/v1/currencies/exchange-rates`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/v1/currencies/exchange-rates?amount=100&from=USD&to=EUR` | USER, PREMIUM_USER, ADMIN | Convert amount |

### 3. Rate Refresh
**Controller**: `RefreshController`
**Base Path**: `/api/v1/currencies/refresh`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| POST | `/api/v1/currencies/refresh` | ADMIN | Trigger manual rate fetch |

### 4. Trend Analysis
**Controller**: `TrendController`
**Base Path**: `/api/v1/currencies/trends`

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| GET | `/api/v1/currencies/trends?from=USD&to=EUR&period=12H` | PREMIUM_USER, ADMIN | Get rate change % |

## Controller Implementation Patterns

### Standard Controller Template
```java
@RestController
@RequestMapping("/api/v1/your-resource")
@Tag(name = "Resource Name", description = "Description for Swagger")
public class YourController {
    
    private final YourService service;
    
    // Constructor injection (no @Autowired)
    public YourController(YourService service) {
        this.service = service;
    }
    
    @GetMapping
    @Operation(summary = "Brief description")
    public ResponseEntity<List<YourDto>> list() {
        return ResponseEntity.ok(service.findAll());
    }
    
    @PostMapping
    @Operation(summary = "Create resource")
    public ResponseEntity<YourDto> create(@Valid @RequestBody YourRequest request) {
        YourDto created = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
```

### Security Configuration
**Security configured via SecurityConfig** (not method-level annotations):
```java
// See: src/main/java/com/example/currency/security/SecurityConfig.java
http.authorizeHttpRequests(auth -> auth
    .requestMatchers("/api/v1/currencies/trends/**").hasAnyRole("PREMIUM_USER", "ADMIN")
    .requestMatchers(HttpMethod.POST, "/api/v1/currencies").hasRole("ADMIN")
    .requestMatchers("/api/v1/currencies/**").authenticated()
);
```

### Validation
**Request validation**:
```java
@PostMapping
public ResponseEntity<?> create(@Valid @RequestBody CurrencyCreateRequest request) {
    // @Valid triggers validation
    // Errors handled by GlobalExceptionHandler
}
```

**Request DTO**:
```java
public record CurrencyCreateRequest(
    @NotEmpty(message = "Currency code cannot be empty")
    @Size(min = 3, max = 3, message = "Currency code must be 3 characters")
    String code
) {}
```

## Response Handling

### Success Responses
```java
// 200 OK with body
return ResponseEntity.ok(data);

// 201 Created with body
return ResponseEntity.status(HttpStatus.CREATED).body(created);

// 204 No Content
return ResponseEntity.noContent().build();
```

### Error Responses
Handled by `GlobalExceptionHandler`:
```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        // Returns 400 with field errors
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        // Returns 500 with error message
    }
}
```

**Error Response Format**:
```json
{
  "timestamp": "2025-11-24T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/currencies"
}
```

## OpenAPI/Swagger Documentation

### Controller Annotations
```java
@Tag(name = "Currencies", description = "Currency management endpoints")
@RestController
@RequestMapping("/api/v1/currencies")
public class CurrencyController {
    
    @Operation(
        summary = "List all currencies",
        description = "Returns a list of all supported currencies in the system",
        responses = {
            @ApiResponse(responseCode = "200", description = "Success"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
        }
    )
    @GetMapping
    public ResponseEntity<List<Currency>> list() { ... }
}
```

### Parameter Documentation
```java
@GetMapping("/exchange-rates")
public ResponseEntity<?> convert(
    @RequestParam @Parameter(description = "Amount in base currency") BigDecimal amount,
    @RequestParam @Parameter(description = "Base currency code (e.g., USD)") String from,
    @RequestParam @Parameter(description = "Target currency code (e.g., EUR)") String to
) { ... }
```

### Access Swagger UI
http://localhost:8080/swagger-ui/index.html

**Authentication**: Click "Authorize" button, use credentials:
- admin / admin123
- premium / premium123  
- user / user123

## Testing Guidelines

### Controller Tests with @WebMvcTest
**Purpose**: Test MVC layer in isolation (no full Spring context)

```java
@WebMvcTest(CurrencyController.class)
class CurrencyControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @MockBean
    private CurrencyService service;
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldCreateCurrency() throws Exception {
        mockMvc.perform(post("/api/v1/currencies")
                .param("currency", "USD")
                .with(csrf()))
            .andExpect(status().isCreated());
    }
}
```

### Validation Tests
```java
@Test
@WithMockUser
void shouldRejectEmptyCurrencyCode() throws Exception {
    mockMvc.perform(post("/api/v1/currencies")
            .param("currency", "")
            .with(csrf()))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").exists());
}
```

### Integration Tests with @SpringBootTest
**Purpose**: Test full request-response cycle

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
@AutoConfigureMockMvc
class CurrencyControllerIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    @WithMockUser(roles = "USER")
    void shouldListCurrencies() throws Exception {
        mockMvc.perform(get("/api/v1/currencies"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }
}
```

## Security Considerations

### Role Hierarchy
```
ADMIN > PREMIUM_USER > USER
```

### Endpoint Access Matrix
| Endpoint | USER | PREMIUM_USER | ADMIN |
|----------|------|--------------|-------|
| GET /currencies | ✅ | ✅ | ✅ |
| POST /currencies | ❌ | ❌ | ✅ |
| GET /exchange-rates | ✅ | ✅ | ✅ |
| POST /refresh | ❌ | ❌ | ✅ |
| GET /trends | ❌ | ✅ | ✅ |

### CSRF Protection
Enabled for POST/PUT/DELETE endpoints. Include CSRF token in requests:
```javascript
// In tests
.with(csrf())

// In browser
// Token auto-included by Spring Security form
```

## Common Patterns

### Service Layer Interaction
```java
@RestController
public class CurrencyController {
    private final CurrencyService service;  // Injected via constructor
    
    @GetMapping
    public ResponseEntity<List<Currency>> list() {
        return ResponseEntity.ok(service.findAll());
    }
}
```

**No business logic in controllers** - delegate to service layer.

## Performance Tips

### Return Full Entities
```java
@GetMapping
public ResponseEntity<List<Currency>> list() {
    return ResponseEntity.ok(service.findAll());
}
```

## Debugging Tips

### Enable Request Logging
**application.yml**:
```yaml
logging:
  level:
    org.springframework.web: DEBUG
    com.example.currency.api: DEBUG
```

### Test Endpoints with curl
```bash
# List currencies (authenticated)
curl -u admin:admin123 http://localhost:8080/api/v1/currencies

# Add currency
curl -u admin:admin123 -X POST "http://localhost:8080/api/v1/currencies?currency=USD"

# Get exchange rate
curl -u user:user123 "http://localhost:8080/api/v1/currencies/exchange-rates?amount=100&from=USD&to=EUR"
```

## Related Files
- Security: `src/main/java/com/example/currency/security/SecurityConfig.java`
- Exception Handling: `src/main/java/com/example/currency/exception/GlobalExceptionHandler.java`
- OpenAPI Config: `src/main/java/com/example/currency/config/OpenApiConfig.java`
- Services: `src/main/java/com/example/currency/service/`
- Tests: `src/test/java/com/example/currency/api/`

## External Documentation
- Spring MVC: https://docs.spring.io/spring-framework/reference/web/webmvc.html
- OpenAPI: https://springdoc.org/
- Spring Security: https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html
- Bean Validation: https://beanvalidation.org/

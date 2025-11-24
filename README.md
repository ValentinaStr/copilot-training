# Currency Exchange Rates Provider Service

Spring Boot service (Java 21) providing up-to-date currency exchange rates from multiple external and mock providers, with scheduled aggregation, caching (Redis), persistence (PostgreSQL + Liquibase), role-based security, and comprehensive testing.

## Features ✅
- ✅ Dynamic currency list management via REST API
- ✅ Scheduled hourly rate refresh (cron) + manual trigger endpoint
- ✅ Integration with external FX API (api.exchangerate.host - configurable)
- ✅ 2 mock provider microservices (randomized rates on ports 8081, 8082)
- ✅ Aggregated best/latest rates selection
- ✅ Trend percentage calculations over periods (12H, 10D, 3M, 1Y)
- ✅ Redis distributed cache for fast rate access
- ✅ PostgreSQL historical storage with Liquibase migrations
- ✅ Role-based access control (USER, PREMIUM_USER, ADMIN)
- ✅ Bean validation + global exception handling (@RestControllerAdvice)
- ✅ Swagger/OpenAPI 3 documentation with Basic Auth
- ✅ Quality gates: Checkstyle (0 violations), PMD (BUILD SUCCESS), Jacoco, PIT (88% mutation coverage)
- ✅ Comprehensive testing: Unit, @WebMvcTest, Integration (TestContainers), WireMock (14 tests)

## Tech Stack
- **Language**: Java 21 (Records, Pattern Matching)
- **Framework**: Spring Boot 3.2.0
- **Build**: Maven
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **Migrations**: Liquibase (YAML)
- **Security**: Spring Security with BCrypt
- **Testing**: JUnit 5, Mockito, TestContainers, WireMock
- **Quality**: Checkstyle, PMD, Jacoco, PIT
- **API Docs**: springdoc-openapi 2.3.0
- **Resilience**: Resilience4j (circuit breaker, retry)
- **Containerization**: Docker, Docker Compose

## Quick Start
```bash
# Start all services (app, postgres, redis, 2 mock providers)
docker compose up -d --build

# Access Swagger UI
http://localhost:8080/swagger-ui/index.html

# Login with test users
# admin / password (ADMIN role)
# premium / password (PREMIUM_USER role)
# user / password (USER role)

# Run all tests
mvn test

# Run quality checks
mvn checkstyle:check    # Checkstyle validation
mvn pmd:check           # PMD static analysis
mvn verify              # All checks + tests + Jacoco coverage
```

## API Endpoints

### GET /api/v1/currencies
List all currencies. **Auth**: USER, PREMIUM_USER, ADMIN

### POST /api/v1/currencies
Add a new currency. **Auth**: ADMIN
```json
{"code": "USD"}
```

### GET /api/v1/currencies/exchange-rates
Get exchange rate. **Auth**: USER, PREMIUM_USER, ADMIN
```
?from=USD&to=EUR&amount=100
```

### POST /api/v1/currencies/refresh
Manually trigger rate refresh. **Auth**: ADMIN

### GET /api/v1/currencies/trends
Get trend percentage change. **Auth**: PREMIUM_USER, ADMIN
```
?from=USD&to=EUR&period=12H
```

## Project Structure
```
src/main/java/com/example/currency/
├── api/              # REST controllers
├── cache/            # Redis cache service
├── config/           # Spring configuration (Redis, OpenAPI)
├── domain/           # JPA entities (Currency, ExchangeRate, User, Role)
├── exception/        # Custom exceptions + @RestControllerAdvice
├── provider/         # External & mock provider integrations
├── repository/       # Spring Data JPA repositories
├── schedule/         # @Scheduled rate refresh
├── security/         # Spring Security configuration
└── service/          # Business logic layer

src/test/java/com/example/currency/
├── api/              # Controller tests (@WebMvcTest)
├── provider/         # WireMock tests (14 tests)
└── security/         # Security integration tests (18 tests)

db/changelog/         # Liquibase migrations (YAML)
docker/               # Mock provider Dockerfiles
docker-compose.yml    # Multi-container orchestration
checkstyle.xml        # Checkstyle configuration (140 char line length)
```

## Quality Metrics
- **Tests**: 51+ tests (unit, integration, WireMock)
- **Jacoco Coverage**: 58% (instruction coverage)
- **PIT Mutation Score**: 38% (improving)
- **Checkstyle**: 0 violations ✅
- **PMD**: BUILD SUCCESS ✅
- **WireMock**: 14 tests validating external API calls ✅

## Quality Gates
Run all quality checks in one command:

```bash
# Full quality gate: tests + Checkstyle + PMD + Jacoco + PIT
mvn verify -Pquality-gates

# Quick verification (tests + Checkstyle + PMD + Jacoco)
mvn verify

# Only mutation testing
mvn verify -Pmutation-testing
```

**Quality Checks Included:**
- ✅ Unit & Integration Tests
- ✅ Checkstyle (code style, 140 char line length)
- ✅ PMD (static code analysis)
- ✅ Jacoco (code coverage report)
- ✅ PIT (mutation testing - only with `-Pquality-gates`)

Reports generated in:
- `target/site/jacoco/index.html` - Code coverage
- `target/pit-reports/index.html` - Mutation testing
- `target/checkstyle-result.xml` - Style violations
- `target/pmd.xml` - Static analysis

## Development Notes
- **Java 21 Features**: Records used for DTOs (CurrencyCreateRequest, ConversionResponse, TrendResponse)
- **Lombok**: @Data, @AllArgsConstructor, @NoArgsConstructor, @Builder
- **Logging**: Structured JSON logging (Logback + logstash-encoder) with MDC traceId
- **Security**: All endpoints require authentication; use Basic Auth in Swagger UI
- **Migrations**: Never modify existing Liquibase changesets; create new ones
- **Testing**: TDD approach; run `mvn verify -Pquality-gates` before commits

## License
Internal/educational use.

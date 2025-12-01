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
- ✅ Quality gates: Checkstyle, PMD, Jacoco (≥80%), PIT mutation testing
- ✅ Comprehensive testing: Unit, Integration, WireMock, TestContainers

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
- **Resilience**: Resilience4j (retry)
- **Containerization**: Docker, Docker Compose

## Quick Start
```bash
# Start all services (app, redis, 2 mock providers). PostgreSQL is optional locally;
# integration tests use Testcontainers and do not require a local Postgres instance.
docker compose up -d --build

# Access Swagger UI
http://localhost:8080/swagger-ui/index.html

# Login with test users
# admin / password (ADMIN role)
# premium / password (PREMIUM_USER role)
# user / password (USER role)

# Run unit tests (fast, H2 in-memory)
mvn test -Dtest=SecurityConfigTest

# Run a single integration test (requires Docker running locally for Testcontainers)
mvn -Dtest=com.example.currency.api.CurrencyControllerIntegrationTest test

# Run all tests and quality gates (default behavior used in CI)
mvn verify

# Quick quality checks
mvn checkstyle:check    # Checkstyle validation
mvn pmd:check           # PMD static analysis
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

## Deployment

### AWS EC2 (Free Tier)

Deploy on AWS t2.micro instance (free for 12 months):

```bash
# See detailed guide
cat aws-deployment/README.md

# Quick deploy with automated script
./aws-deployment/ec2-setup.sh
```

**Requirements**: AWS account, EC2 t2.micro instance, Java 21, Docker

**Automated deployment**: GitHub Actions workflow available (manual trigger)

See [`aws-deployment/`](./aws-deployment/) for complete AWS deployment documentation.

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

## Documentation

Detailed documentation in `/docs`:
- [Task Requirements](docs/Task.txt) - Original project requirements
- [External Integrations](docs/EXTERNAL_INTEGRATIONS.md) - Provider APIs configuration
- [Contributing Guide](docs/CONTRIBUTING.md) - Development guidelines

**AI Agent Artifacts** (in root):
- [agent.md](agent.md) - AI work session log
- [TASKS.md](TASKS.md) - Detailed implementation breakdown

## Quality Metrics
- **Jacoco Coverage**: ≥80% (enforced at build time)
- **PIT Mutation**: ≥70% threshold
- **Checkstyle**: 0 violations enforced
- **PMD**: Static analysis enforced
- **Tests**: Unit, Integration, WireMock, TestContainers

## Quality Gates

CI behavior (recommended):

- On pull requests (fast feedback):
	- `mvn verify` — runs tests, Checkstyle, PMD and Jacoco (no PIT mutation testing)

- On `master` (full quality gates):
	- `mvn verify -Pquality-gates` — runs the full pipeline including PIT mutation testing

```bash
# PRs (fast):
mvn verify

# Master (full):
mvn verify -Pquality-gates
```

Notes:
- Integration tests that use Testcontainers require Docker to be available on the machine running the tests (locally or in CI). Testcontainers will start a temporary PostgreSQL container, so the CI workflow no longer needs a separately defined PostgreSQL service.
- Unit tests continue to use H2 in-memory for speed and isolation.

Reports: `target/site/jacoco/index.html`, `target/pit-reports/index.html`

## Development Notes
- **Java 21 Features**: Records used for DTOs (CurrencyCreateRequest, ConversionResponse, TrendResponse)
- **Lombok**: @Data, @AllArgsConstructor, @NoArgsConstructor, @Builder
- **Logging**: Structured JSON logging (Logback + logstash-encoder) with MDC traceId
- **Security**: All endpoints require authentication; use Basic Auth in Swagger UI
- **Migrations**: Never modify existing Liquibase changesets; create new ones
- **Testing**: TDD approach; run `mvn verify -Pquality-gates` before commits

## License
Internal/educational use.

## GitHub MCP (optional)

This repository includes example MCP server configurations for local developer tooling in `/.vscode/mcp-servers.json`.

To run the GitHub MCP server (useful for AI assistants that consume project context):

1. Create a Personal Access Token with minimal `repo` read permissions and set it in your environment:

```powershell
setx GITHUB_PERSONAL_ACCESS_TOKEN "ghp_..."
# Restart your terminal after setx
```

2. Start the GitHub MCP helper (provided):

```powershell
./scripts/start-github-mcp.ps1
```

3. In VS Code, open the MCP extension settings and select the `github` server defined in `/.vscode/mcp-servers.json`.

Security: Do not expose the MCP server publicly. The PAT should be kept private and not committed to the repository.

### Context7 (local, lightweight)

If you prefer a lightweight local MCP server that doesn't require a GitHub PAT, use **Context7**. It indexes your local repository and exposes context to MCP-aware VS Code extensions.

Start it from the repo root:

```powershell
./scripts/start-context7-mcp.ps1
```

The server will index the current directory (project root) and make it available to the VS Code MCP extension under the `context7` entry defined in `/.vscode/mcp-servers.json`.

To run headless (background) use PowerShell job or `Start-Process`:

```powershell
Start-Process -FilePath "npx" -ArgumentList "-y @context7/mcp-server" -NoNewWindow
```



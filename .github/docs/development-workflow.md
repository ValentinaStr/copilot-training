# Development Workflow - Currency Exchange Service

## Running Locally

### Option A: Docker Compose (Full Stack)

```powershell
# Start all 5 containers: app, postgres, redis, mock-alpha, mock-beta
docker compose up -d --build

# View application logs
docker compose logs -f app

# Stop all containers
docker compose down

# Stop and remove volumes (clean slate)
docker compose down -v
```

**Containers**:
- `app` - Spring Boot application (port 8080)
- `postgres` - PostgreSQL database (port 5432)
- `redis` - Redis cache (port 6379)
- `mock-provider-alpha` - Mock rate provider (port 8081)
- `mock-provider-beta` - Mock rate provider (port 8082)

### Option B: Local App + Docker Dependencies

```powershell
# Start only dependencies
docker compose up -d postgres redis mock-provider-alpha mock-provider-beta

# Run app locally (easier debugging)
mvn spring-boot:run
```

**Benefits**:
- Faster restart cycles
- IDE debugging support
- Live reload with Spring DevTools

---

## Access Points

### Swagger UI
- URL: http://localhost:8080/swagger-ui/index.html
- Auth: Click "Authorize" → Basic Auth: `admin` / `password`
- Explore all endpoints with interactive forms

### Health Check
```powershell
curl http://localhost:8080/actuator/health
```

### Test Endpoints
```powershell
# Get all currencies (requires USER role)
curl -u user:password http://localhost:8080/api/v1/currencies

# Convert 100 USD to EUR (requires USER role)
curl -u user:password "http://localhost:8080/api/v1/currencies/exchange-rates?from=USD&to=EUR&amount=100"

# Manually trigger refresh (requires ADMIN role)
curl -X POST -u admin:password http://localhost:8080/api/v1/currencies/refresh

# Get trend analysis (requires PREMIUM_USER role)
curl -u premium:password "http://localhost:8080/api/v1/currencies/trends?base=USD&target=EUR&period=WEEK"
```

---

## Testing Workflow

### Quick Feedback Loop

```powershell
# Unit tests only (~5 seconds)
mvn test

# Watch mode (re-run on file changes) - requires Maven Surefire plugin config
mvn test -Dsurefire.rerunFailingTestsCount=0
```

### Quality Gates

```powershell
# Quick gate: tests + Checkstyle + PMD + Jacoco (no PIT mutation)
mvn verify

# Full gate: tests + Checkstyle + PMD + Jacoco + PIT mutation (~2-3 minutes)
mvn verify -Pquality-gates
```

**Enforcement**:
- Jacoco ≥80% coverage (build FAILS if below)
- Checkstyle 0 violations
- PMD BUILD SUCCESS

### View Reports

```powershell
# Open coverage report in browser
Start-Process target/site/jacoco/index.html

# Open mutation report
Start-Process target/pit-reports/index.html
```

---

## Debugging Common Issues

### Port 8080 Already in Use

```powershell
# Find process using port 8080
Get-NetTCPConnection -LocalPort 8080 -State Listen | Select-Object OwningProcess

# Kill process (replace PID)
Stop-Process -Id <PID> -Force

# Or check Docker containers
docker ps
docker stop <container-id>
```

### Mock Providers Not Resolving

**Error**: `Failed to resolve 'mock-provider-alpha'`

**Solution**: Start mock containers BEFORE app

```powershell
# Correct order
docker compose up -d mock-provider-alpha mock-provider-beta
mvn spring-boot:run
```

### SSL Handshake Errors

**Error**: `javax.net.ssl.SSLHandshakeException` from ExchangerateHostProvider or FixerIoProvider

**Impact**: Non-blocking (providers return empty list, RandomMockProvider provides fallback)

**Fixes**:
1. Add certificates to Java truststore
2. Rely on mock providers in dev (disable external in `application.yml`)
3. Ignore in dev (service degrades gracefully)

### Database Migration Conflicts

**Error**: Liquibase checksum mismatch

**Solution**:
```powershell
# Clean database and restart
docker compose down -v
docker compose up -d postgres
mvn liquibase:update  # Or restart app
```

**Prevention**: NEVER modify existing Liquibase changeSets. Always create new ones.

### Redis Connection Refused

**Impact**: Non-blocking (service uses in-memory cache only)

**Fix**:
```powershell
# Check Redis container
docker compose ps redis

# Restart if needed
docker compose restart redis
```

---

## Development Best Practices

### 1. TDD Workflow

```
1. Write failing test first
2. Implement minimal code to pass
3. Run tests: mvn test
4. Refactor for clarity
5. Re-run tests
6. Commit when green
```

### 2. Commit Workflow

```powershell
# Before commit
mvn test                   # Quick sanity check
mvn checkstyle:check       # Style violations
mvn pmd:check              # Static analysis

# Full gate (before push)
mvn verify -Pquality-gates

# Commit only when ALL green
git add .
git commit -m "feat: add new currency provider"
git push
```

### 3. Code Style Enforcement

```powershell
# Check style violations
mvn checkstyle:check

# Generate detailed report
mvn checkstyle:checkstyle
Start-Process target/site/checkstyle.html
```

**Key Rules**:
- LineLength: max 140 characters
- NeedBraces: always use `{}`
- UnusedImports: remove all unused

### 4. Clean Build

```powershell
# Remove all build artifacts
mvn clean

# Clean + rebuild + test
mvn clean verify
```

---

## Liquibase Workflow

### Schema Location
`src/main/resources/db/changelog/master.xml`

### Adding New Migration

**Rule**: NEVER modify existing changeSets

```xml
<!-- Add to master.xml -->
<changeSet id="010-add-provider-column" author="yourname">
    <addColumn tableName="exchange_rates">
        <column name="provider_name" type="VARCHAR(50)"/>
    </addColumn>
</changeSet>
```

### Rollback Migration

```powershell
# Rollback 1 changeset
mvn liquibase:rollback -Dliquibase.rollbackCount=1

# Rollback to specific tag
mvn liquibase:rollback -Dliquibase.rollbackTag=v1.0
```

### Generate Changelog from Existing DB

```powershell
mvn liquibase:generateChangeLog
```

---

## Configuration Management

### Environment Variables

```powershell
# Set API key (PowerShell)
$env:FIXER_API_KEY = "your-secret-key"
mvn spring-boot:run

# Set multiple vars
$env:FIXER_API_KEY = "key1"
$env:EXCHANGERATE_HOST_API_KEY = "key2"
mvn spring-boot:run
```

### Override Application Properties

```powershell
# Override via command line
mvn spring-boot:run -Dspring-boot.run.arguments="--rates.external.fixer-io.enabled=true --rates.external.fixer-io.api-key=mykey"
```

### Profile-Specific Config

Create `application-dev.yml`:
```yaml
rates:
  external:
    fixer-io:
      enabled: false  # Disable in dev
    exchangerate-host:
      enabled: true
```

Run with profile:
```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

---

## Performance Profiling

### Enable Actuator Metrics

Add to `application.yml`:
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus
```

### View Metrics

```powershell
# All available metrics
curl http://localhost:8080/actuator/metrics

# Specific metric (e.g., HTTP requests)
curl http://localhost:8080/actuator/metrics/http.server.requests
```

### Prometheus Scraping

```powershell
# Prometheus format
curl http://localhost:8080/actuator/prometheus
```

---

## Git Workflow

### Branch Naming
- `main` - stable production branch
- `feature/<scope>` - new features
- `fix/<issue>` - bug fixes
- `hotfix/<critical>` - urgent production fixes

### Commit Format
```
<type>: <imperative summary>

[optional body with rationale]

[optional footer with references]
```

**Types**: `feat`, `fix`, `refactor`, `docs`, `test`, `chore`

**Examples**:
```
feat: add support for GBP currency
fix: prevent stale cache on Redis failure
refactor: extract rate comparison to utility method
test: add WireMock tests for timeout scenarios
```

### Before Pull Request

```powershell
# Rebase on latest main
git checkout main
git pull
git checkout feature/my-feature
git rebase main

# Run full quality gate
mvn verify -Pquality-gates

# Push (force if rebased)
git push --force-with-lease
```

---

## Useful Scripts

### Clean Everything

```powershell
# Stop Docker, clean Maven, remove logs
docker compose down -v
mvn clean
Remove-Item -Path target -Recurse -Force -ErrorAction SilentlyContinue
Remove-Item -Path *.log -Force -ErrorAction SilentlyContinue
```

### Quick Health Check

```powershell
# Check all services
docker compose ps
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health  # mock-alpha
curl http://localhost:8082/actuator/health  # mock-beta
```

### View All Logs

```powershell
# Follow all container logs
docker compose logs -f

# Specific service
docker compose logs -f app

# Last 100 lines
docker compose logs --tail=100 app
```

---

## Resources

- **Swagger API Docs**: http://localhost:8080/swagger-ui/index.html
- **Health Endpoint**: http://localhost:8080/actuator/health
- **Project README**: `README.md`
- **Architecture Details**: `.github/docs/architecture.md`
- **Testing Guide**: `.github/docs/testing-guide.md`

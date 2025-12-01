# Copilot Instructions - Currency Exchange Service

**Quick Reference**: See detailed docs in `.github/docs/`: `architecture.md`, `testing-guide.md`, `development-workflow.md`

## Core Architecture (Read This First!)

Multi-provider rate aggregation: 2 external APIs + 2 Docker mocks + 1 fallback → PostgreSQL storage + two-level cache (in-memory + Redis) → REST API with role-based security.

### Critical Data Flow
```
Startup/Hourly → ProviderAggregationService.refreshAll()
  → All enabled providers → Select newest rate per pair
  → PostgreSQL save → RatesCacheService.updateIfFresher()
  → In-Memory + Redis cache
```

**Key**: Cache = latest rate only; DB = full history. See `architecture.md` for details.

---

## Critical Patterns

### 1. Two-Level Cache (`RatesCacheService`)
- In-memory ConcurrentHashMap (primary, fast)
- Redis (secondary, distributed)
- Graceful degradation if Redis fails
- Cache = latest only; DB = history

### 2. Provider Pattern
- All implement `RateProvider` interface
- `@ConditionalOnProperty` for enablement
- Auto-discovery via constructor injection
- Add new provider → auto-registers (no aggregation code changes)

### 3. WebClient Reuse
```java
// ✅ Inject WebClient.Builder (has logging filter)
public MyProvider(WebClient.Builder builder, @Value("${url}") String url) {
    this.webClient = builder.baseUrl(url).build();
}
```

### 4. Exception-Driven Controllers
- Controllers throw exceptions (no `ResponseEntity<?>` or manual null checks)
- `@RestControllerAdvice` handles all responses
- Custom exceptions: RateNotFoundException (404), CurrencyAlreadyExistsException (409), etc.

## Code Style
- Java 21 features (Records, Pattern Matching)
- Constructor injection (not `@Autowired` fields)
- Stream API over loops
- Max 140 chars, curly braces always
- Lombok: `@Data`, `@Builder`, `LoggerFactory.getLogger()`

## Development Commands

```powershell
# Run full stack
docker compose up -d --build

# Tests + quality gates
mvn verify -Pquality-gates  # Full with PIT (~2-3 min)
mvn verify                   # Quick without PIT
mvn test                     # Unit tests only (~5s)
```

**Access**: Swagger at http://localhost:8080/swagger-ui/index.html (admin/password)

**Troubleshooting**: See `development-workflow.md`

## Database (Liquibase)
- Schema: `src/main/resources/db/changelog/master.xml`
- **NEVER modify existing changeSets** - always create new ones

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

## Testing
- **Unit**: JUnit 5 + Mockito, ≥80% coverage (enforced)
- **Integration**: `@SpringBootTest` + TestContainers (PostgreSQL)
- **External APIs**: WireMock stubs (fast, deterministic)
- **Controllers**: `@WebMvcTest` for validation/security

See `testing-guide.md` for patterns and examples.

## Quality Gates
- **Jacoco**: ≥80% coverage (enforced at build)
- **PIT Mutation**: ≥70% threshold
- **Checkstyle**: 0 violations (LineLength 140, NeedBraces)
- **PMD**: BUILD SUCCESS
- **Reports**: `target/site/jacoco/`, `target/pit-reports/`

## Code Review Checklist
- [ ] WebClient.Builder injected (not create())
- [ ] Provider has @ConditionalOnProperty
- [ ] Controllers throw exceptions (no manual null checks)
- [ ] Test coverage ≥80%
- [ ] Checkstyle/PMD violations fixed
- [ ] Liquibase migration for schema changes
- [ ] Secrets use env vars

## Resources
- **Detailed Docs**: `.github/docs/architecture.md`, `testing-guide.md`, `development-workflow.md`
- **Swagger**: http://localhost:8080/swagger-ui/index.html
- **README**: Quick start guide
- **CONTRIBUTING**: Development guidelines


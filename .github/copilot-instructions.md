# Copilot Instructions - Java Spring Boot Projects

## Project Context
This is a **Currency Exchange Service** built with Spring Boot 3.2.0 and Java 21. It provides REST API for currency exchange rates with role-based security, external provider integrations, caching, and comprehensive testing.

## Code Style & Best Practices

### Java Conventions
- Use **Java 21** features (Records, Pattern Matching, Text Blocks)
- Follow **camelCase** for variables/methods, **PascalCase** for classes
- Line length max **140 characters** (Checkstyle enforced)
- Always use **curly braces** for if/else/for/while statements
- Remove **unused imports** (Checkstyle enforced)

### Spring Boot Patterns
- Use **constructor injection** (avoid `@Autowired` on fields)
- Apply `@Service`, `@Repository`, `@Controller` stereotypes correctly
- Use `@RestController` + `@RequestMapping` for REST APIs
- Leverage `@ConfigurationProperties` for type-safe configuration
- Prefer `Optional<T>` for nullable return types

### Lombok Usage
- `@Data` for DTOs (getters, setters, toString, equals, hashCode)
- `@AllArgsConstructor` + `@NoArgsConstructor` for JPA entities
- `@Builder` for complex object construction
- `@Slf4j` for logging (preferred for new code; existing code uses `LoggerFactory.getLogger()`)

### Stream API & Functional Programming
- Use `Stream API` for collections processing
- Prefer `map()`, `filter()`, `collect()` over loops
- Use method references (`::`) when possible
- Apply `Optional.map()`, `Optional.orElseThrow()` for null safety

## Architecture Guidelines

### Layered Architecture
```
Controllers (REST API) → Services (Business Logic) → Repositories (Data Access)
```
- **Controllers**: Handle HTTP requests, validation, response mapping
- **Services**: Implement business logic, orchestrate operations
- **Repositories**: Spring Data JPA interfaces with custom queries

### Exception Handling
- Use `@RestControllerAdvice` for global exception handling
- Create custom exceptions extending `RuntimeException`
- Return structured error JSON with HTTP status codes
- Example: `CurrencyNotFoundException`, `ExternalProviderException`

### Security
- Configure Spring Security with role-based access control
- **NEVER commit secrets**: API keys, tokens, passwords must use environment variables
- Use `${ENV_VAR_NAME}` in configuration files, never hardcode credentials
- Add sensitive patterns to `.gitignore` immediately
- Use `BCryptPasswordEncoder` for password encryption
- Define endpoint permissions in `SecurityFilterChain`
- Roles: `USER`, `PREMIUM_USER`, `ADMIN`

### External Integrations
- Use `WebClient` (reactive) for HTTP calls
- Apply **Resilience4j** retry with exponential backoff (configured in application.yml)
- Handle timeouts gracefully

## Testing Strategy

### Unit Tests
- Use **JUnit 5** (`@Test`, `@BeforeEach`, `@AfterEach`)
- Mock dependencies with `@Mock`, `@InjectMocks` (Mockito)
- Test business logic in isolation
- Aim for **80%+ code coverage**

### Integration Tests
- Use `@SpringBootTest` for full context testing
- Apply `@Transactional` to rollback test data
- Use **TestContainers** for PostgreSQL integration tests
- Test end-to-end workflows

### WireMock Tests
- Create WireMock stubs for external APIs
- Validate request parameters, headers, and body
- Test error scenarios (404, 500, timeouts)
- Example: `ExternalProviderWireMockTest`

### Controller Tests
- Use `@WebMvcTest` for controller validation
- Test `@Valid` annotations with `MockMvc`
- Verify validation error responses
- Test security constraints with `@WithMockUser`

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

## Database & Migrations

### Liquibase
- All schema changes via migrations in `db/changelog/`
- Format: YAML (preferred), XML, SQL, JSON
- Never modify existing migrations (create new ones)
- Use meaningful changeSet IDs

### Spring Data JPA
- Use interface repositories extending `JpaRepository`
- Define custom queries with `@Query` annotation
- Apply `@Transactional` on service methods
- Use `findById()`, `existsById()`, `save()`, `delete()`

## API Documentation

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

## Docker & Deployment

### Docker Compose
- Define services: app, postgres, redis, mock-providers
- Use health checks for service dependencies
- Configure environment variables
- Mount volumes for persistent data

### Dockerfile
- Multi-stage build: Maven build → JRE runtime
- Use slim JRE images (Eclipse Temurin)
- Expose necessary ports
- Set proper Java memory options

## Common Patterns

### Caching
- Use `@Cacheable`, `@CacheEvict`, `@CachePut` annotations
- Configure Redis for distributed caching
- Define cache names in configuration
- Implement cache key strategies

### Scheduling
- Use `@Scheduled` for periodic tasks
- Configure thread pool for async execution
- Use cron expressions or fixed rates
- Example: Refresh exchange rates every hour

### Validation
- Apply `@Valid` on controller method parameters
- Use `@NotNull`, `@NotEmpty`, `@NotBlank` on fields
- Create custom validators with `@Constraint`
- Return 400 Bad Request for validation errors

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
- Jacoco Coverage: 58% (target 60-80%)
- PIT Mutation Score: 38% (threshold 70%, improving)
- Checkstyle: 0 violations ✅
- PMD: BUILD SUCCESS ✅

**Reports location:**
- `target/site/jacoco/index.html` - Code coverage
- `target/pit-reports/index.html` - Mutation testing
- `target/checkstyle-result.xml` - Style violations
- `target/pmd.xml` - Static analysis

## Code Review Checklist
- [ ] Tests cover new functionality
- [ ] Quality gates pass: `mvn verify -Pquality-gates`
- [ ] Checkstyle: 0 violations
- [ ] PMD: BUILD SUCCESS
- [ ] Jacoco coverage maintained or improved
- [ ] No unused imports or variables
- [ ] Proper exception handling
- [ ] Security constraints applied
- [ ] API documented with Swagger annotations
- [ ] Liquibase migrations for schema changes
- [ ] Docker services configured correctly

## Resources
- Spring Boot Docs: https://spring.io/projects/spring-boot
- Spring Security: https://spring.io/projects/spring-security
- Liquibase: https://www.liquibase.org/
- TestContainers: https://www.testcontainers.org/
- WireMock: https://wiremock.org/

---

**Remember**: Quality over speed. Write clean, testable, maintainable code. Follow SOLID principles and DRY (Don't Repeat Yourself).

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
- Run OWASP Dependency Check: `mvn org.owasp:dependency-check-maven:check` weekly and pre-release.
- Integrate Dependabot/Snyk for continuous CVE monitoring.
- Suppress only verified false positives (`dependency-check-suppressions.xml`).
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

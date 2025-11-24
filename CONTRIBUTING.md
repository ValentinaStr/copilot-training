# Contributing Guidelines

Thank you for contributing to the Currency Exchange Service.
These guidelines codify our workflow, quality gates, and AI assistance usage.

## Workflow Overview
1. Create branch: `feature/<scope>` or `hotfix/<issue>`
2. Write a failing test first (TDD)
3. Implement minimal code to pass
4. Refactor safely
5. Run: `mvn test && mvn checkstyle:check && mvn pmd:check`
6. Verify mutation coverage (optional before PR): `mvn org.pitest:pitest-maven:mutationCoverage`
7. Security scan (at least daily / pre-release): `mvn org.owasp:dependency-check-maven:check`
8. Open PR only when all checks are green

## Code Style
- Java 21 features allowed (records, pattern matching)
- Max line length: 140 chars
- Always use braces for control statements
- Prefer constructor injection
- Remove unused imports before commit
- Use Lombok for DTO/entities (@Getter/@Setter/@EqualsAndHashCode)

## Testing Requirements
- Unit tests: isolate business logic (Mockito for collaborators)
- Integration tests: SpringBootTest + TestContainers for PostgreSQL
- WireMock tests: external provider request + error scenarios
- Controller tests: validation + security roles
- Mutation coverage target ≥ 70% (current ~88%)

## Logging & Observability
- Structured JSON (Logstash encoder)
- MDC `traceId` set per incoming request
- Outbound WebClient logs: START / END / ERROR with `durationMs`
- DO NOT log secrets, credentials, tokens

## Security
- Roles: USER / PREMIUM_USER / ADMIN
- Passwords: BCrypt
- Basic Auth security scheme in OpenAPI (authorize button visible)
- Dependency vulnerability checks are mandatory pre-release

## Database & Migrations
- All schema evolution via Liquibase changelog YAML
- Never modify existing changeSets; append a new one

## Caching & Resilience
- Redis for cache (`@Cacheable` annotated service methods)
- Resilience4j CircuitBreaker/Retry for providers

## Commit Format
`<type>: <imperative summary>`
Types: feat | fix | refactor | docs | test | chore
Example: `feat: add provider timeout fallback`

Commit body (optional): rationale + any non-obvious decisions.

## Pull Request Checklist
- [ ] Tests added / updated
- [ ] Checkstyle 0 violations
- [ ] PMD build success
- [ ] Mutation coverage threshold met
- [ ] No unused imports
- [ ] OpenAPI annotations updated if API changed
- [ ] Liquibase migration included for schema changes
- [ ] Logging fields consistent (no sensitive data)

## AI Assistance Disclosure
Some auxiliary files and refactors were produced with the help of GitHub Copilot (AI assistant). See `AI_ASSISTANCE.md` for an auditable list. Human review is required for all logic changes.

## How to Add a Provider
1. Implement a `*Provider` class using `WebClient`
2. Add error handling + circuit breaker config
3. Add WireMock stubs for success + failure + timeout
4. Add tests verifying aggregation fallback behavior
5. Document in README and OpenAPI if new endpoints appear

## Branch Hygiene
- Rebase on latest `main` before PR
- Squash trivial fix commits
- Avoid large unrelated changes in a single PR

## Performance Notes
- Reuse configured `WebClient.Builder` bean
- Avoid blocking calls in reactive chains
- Batch DB writes only if volume increases (future enhancement)

## Review Philosophy
Favor clarity, correctness, and testability. If trade-offs were made (performance vs clarity), document them in the PR description.

## License & Attribution
No license headers added by AI. Contributors remain responsible for verifying compliance and attribution.

---
By opening a PR you assert you ran required quality gates and accept responsibility for changes. Happy contributing!

# Changelog

All notable changes will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/) and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]
- Initial public release preparation

## [0.1.0] - 2025-11-21
### Added
- Core currency exchange service (Spring Boot 3.2.0, Java 21)
- Structured JSON logging (MDC traceId, outbound WebClient filter)
- Security (roles USER, PREMIUM_USER, ADMIN; Basic Auth scheme in OpenAPI)
- External providers with WireMock test coverage
- Redis caching, PostgreSQL persistence, Liquibase migrations
- Quality gates: Checkstyle, PMD, PIT mutation testing, OWASP dependency check
- Documentation: README, CONTRIBUTING, AI assistance evidence

### Changed
- Refactored entities to use Lombok

### Fixed
- YAML parsing for periods list
- Swagger Basic Auth authorize button visibility

[Unreleased]: https://example.com/compare/0.1.0...HEAD
[0.1.0]: https://example.com/releases/tag/0.1.0

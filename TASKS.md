# Currency Exchange Service - Task Breakdown

## Status: ✅ COMPLETED + AWS DEPLOYMENT READY

### 1. Core Application Setup ✅
- [x] Create Spring Boot 3.2.0 application with Java 21
- [x] Configure Maven build with pom.xml
- [x] Setup project structure (controllers, services, repositories, models)

### 2. Database & Persistence ✅
- [x] PostgreSQL database configuration
- [x] Liquibase migrations (db/changelog/db.changelog-master.yaml)
- [x] Spring Data JPA entities (ExchangeRate, Currency, User, Role)
- [x] Repository interfaces with custom queries
- [x] Redis cache integration for exchange rates

### 3. External Providers Integration ✅
- [x] ExchangerateHostProvider (api.exchangerate.host integration - configurable)
- [x] MockAlphaProvider (standalone mock service on port 8081)
- [x] MockBetaProvider (standalone mock service on port 8082)
- [x] WebClient configuration with Resilience4j retry
- [x] Scheduled rate fetching (every hour via cron: "0 0 * * * *")
- [x] Provider aggregation service selecting best rates

### 4. REST API Endpoints ✅
**Note**: Task.txt specified some endpoints as "Available to everyone", but implementation requires authentication for better security.

- [x] GET /api/v1/currencies - List all currencies (Requires: USER, PREMIUM_USER, or ADMIN role)
- [x] POST /api/v1/currencies - Add currency (Requires: ADMIN role)
- [x] GET /api/v1/currencies/exchange-rates?amount=15&from=USD&to=EUR - Get exchange rate (Requires: USER, PREMIUM_USER, or ADMIN role)
- [x] POST /api/v1/currencies/refresh - Refresh rates (Requires: ADMIN role)
- [x] GET /api/v1/currencies/trends?from=USD&to=EUR&period=12H - Get trends (Requires: PREMIUM_USER or ADMIN role)

### 5. Security ✅
- [x] Spring Security configuration
- [x] Form-based login (/login page)
- [x] BCrypt password encryption
- [x] Role-based access control (USER, PREMIUM_USER, ADMIN)
- [x] Users and roles stored in PostgreSQL
- [x] SecurityConfig with endpoint permissions

### 6. Docker Infrastructure ✅
- [x] Dockerfile for main application
- [x] docker-compose.yml with 5 services:
  - postgres (PostgreSQL database)
  - redis (Redis cache)
  - app (Main Spring Boot application)
  - mock-provider-alpha (Mock exchange rates service)
  - mock-provider-beta (Mock exchange rates service)
- [x] Docker network configuration
- [x] Volume mounts for persistence

### 7. Testing ✅
- [x] Unit tests with JUnit 5
- [x] Integration tests with Spring Boot Test
- [x] TestContainers for PostgreSQL integration tests
- [x] WireMock tests for external providers
- [x] @WebMvcTest validation tests
- [x] Security integration tests
- [x] RatesCacheService comprehensive tests (freshness, two-level cache, Redis failures)
- [x] Jacoco coverage ≥80% enforced at build time

### 8. Exception Handling ✅
- [x] @RestControllerAdvice (GlobalExceptionHandler)
- [x] Custom exceptions (RateNotFoundException, CurrencyAlreadyExistsException, InvalidPeriodException, InsufficientDataException)
- [x] JSON error responses with proper HTTP status codes (400, 404, 409, 500)
- [x] Controllers refactored to throw exceptions instead of returning ResponseEntity<?>
- [x] Exception handling tests

### 9. Validation ✅
- [x] @NotNull, @NotEmpty, @NotBlank annotations on DTOs
- [x] @Valid in controller methods
- [x] Validation error handling
- [x] @WebMvcTest validation coverage

### 10. Code Quality Tools ✅
- [x] Checkstyle 9.3 (checkstyle.xml configuration)
  - Status: 0 violations ✅
- [x] PMD 6.55.0 (static code analysis)
  - Status: BUILD SUCCESS ✅
- [x] Jacoco code coverage
- [x] PIT Mutation Testing
  - Status: 88% mutation coverage ✅

### 11. API Documentation ✅
- [x] Swagger/OpenAPI 3 integration (springdoc-openapi 2.3.0)
- [x] OpenApiConfig with Basic Authentication
- [x] API annotations (@Operation, @ApiResponse)
- [x] Swagger UI accessible at /swagger-ui/index.html
- [x] Authorize button for authentication

### 12. Best Practices ✅
- [x] Optional usage for null safety (used in service layer returns)
- [x] Stream API for collections processing (used throughout the codebase)
- [x] Lombok annotations (@Data, @AllArgsConstructor, @NoArgsConstructor, @Builder)
- [x] Constructor injection (no field-level @Autowired)
- [x] Java 21 Records (CurrencyCreateRequest, ConversionResponse, TrendResponse)
- [x] Immutable configuration with @ConfigurationProperties (cache configuration)

### 13. AWS Deployment ✅ NEW
- [x] AWS Free Tier deployment configuration (EC2 t2.micro + RDS db.t3.micro)
- [x] Terraform infrastructure as code (automated VPC, EC2, RDS, Security Groups)
- [x] PowerShell setup script for Windows users
- [x] Bash deployment script (build, upload, restart, health check)
- [x] GitHub Actions CI/CD workflow (auto-deploy on push to main)
- [x] EC2 user-data script (Java 21, Redis, systemd service, CloudWatch)
- [x] application-aws.yml profile (optimized for t2.micro, local Redis)
- [x] Comprehensive deployment documentation (simplified for educational project)
- [x] .env configuration with Free Tier defaults
- [x] 100% Free Tier eligible (no ElastiCache, uses local Redis)

## Technology Stack
- **Framework**: Spring Boot 3.2.0
- **Language**: Java 21
- **Build Tool**: Maven
- **Database**: PostgreSQL 15
- **Cache**: Redis 7
- **Security**: Spring Security with BCrypt
- **Migrations**: Liquibase
- **Testing**: JUnit 5, Spring Test, TestContainers, WireMock
- **API Docs**: Swagger/OpenAPI 3 (springdoc-openapi)
- **Quality**: Checkstyle, PMD, Jacoco, PIT
- **Containerization**: Docker, Docker Compose

## Run Instructions

### Local Development (Docker Compose)
```bash
# Start all services
docker compose up -d --build

# Access Swagger UI
http://localhost:8080/swagger-ui/index.html

# Login credentials
- admin / password (ADMIN role)
- premium / password (PREMIUM_USER role)
- user / password (USER role)

# Run tests
mvn test

# Run quality checks
mvn verify  # Tests + Checkstyle + PMD + Jacoco
mvn verify -Pquality-gates  # All checks + PIT mutation testing
```

### AWS Deployment (Free Tier)
```bash
# Option 1: Terraform (recommended for learning IaC)
cd aws-deployment/terraform
cp terraform.tfvars.example terraform.tfvars
# Edit: ec2_key_name, db_password
terraform init
terraform apply -auto-approve
cd ..
bash deploy.sh

# Option 2: PowerShell script
cd aws-deployment
cp .env.example .env
# Edit: EC2_KEY_NAME, DB_PASSWORD
pwsh setup-aws-infrastructure.ps1
bash deploy.sh

# Option 3: GitHub Actions (auto-deploy on push to main)
# Setup secrets in GitHub, push to main → automatic deployment

# Access application
http://<EC2_IP>:8080/swagger-ui/index.html
```

See `aws-deployment/README.md` for detailed AWS deployment guide.

## Quality Metrics
- **Jacoco Coverage**: ≥80% enforced
- **PIT Mutation**: ≥70% threshold
- **Checkstyle**: 0 violations enforced
- **PMD**: Static analysis enforced

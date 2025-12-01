package com.example.currency;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for integration tests using Testcontainers with PostgreSQL.
 * All integration tests requiring a real database should extend this class.
 * 
 * Unit tests (without database or using mocks) should NOT extend this class - use H2 or mocks instead.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
public abstract class AbstractIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("currency_test")
            .withUsername("test_user")
            .withPassword("test_password")
            .withReuse(true); // Reuse container across test classes for speed

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        String useExisting = System.getenv("USE_EXISTING_POSTGRES");
        if ("true".equalsIgnoreCase(useExisting)) {
            // If an external Postgres is already running (e.g. docker-compose), prefer it.
            String url = System.getenv().getOrDefault("EXISTING_POSTGRES_URL", "jdbc:postgresql://localhost:5432/currency_test");
            String user = System.getenv().getOrDefault("EXISTING_POSTGRES_USER", "currency_user");
            String pass = System.getenv().getOrDefault("EXISTING_POSTGRES_PASSWORD", "currency_pass");
            registry.add("spring.datasource.url", () -> url);
            registry.add("spring.datasource.username", () -> user);
            registry.add("spring.datasource.password", () -> pass);
            registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
            return;
        }
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }
}

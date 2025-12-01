package com.example.currency.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_UPPER=false",
    "spring.datasource.driverClassName=org.h2.Driver"
})
class SecurityConfigTest {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldProvidePasswordEncoder() {
        assertThat(passwordEncoder).isNotNull();
    }

    @Test
    void shouldEncodeDifferentPasswordsToDifferentHashes() {
        String password1 = "password123";
        String password2 = "differentPassword";

        String encoded1 = passwordEncoder.encode(password1);
        String encoded2 = passwordEncoder.encode(password2);

        assertThat(encoded1).isNotEqualTo(encoded2);
    }

    @Test
    void shouldMatchEncodedPassword() {
        String rawPassword = "mySecret123";
        String encodedPassword = passwordEncoder.encode(rawPassword);

        assertThat(passwordEncoder.matches(rawPassword, encodedPassword)).isTrue();
    }

    @Test
    void shouldNotMatchWrongPassword() {
        String rawPassword = "mySecret123";
        String wrongPassword = "wrongPassword";
        String encodedPassword = passwordEncoder.encode(rawPassword);

        assertThat(passwordEncoder.matches(wrongPassword, encodedPassword)).isFalse();
    }

    @Test
    void shouldUseBCryptEncoder() {
        String password = "test";
        String encoded = passwordEncoder.encode(password);

        // BCrypt hashes start with $2a$, $2b$, or $2y$
        assertThat(encoded).matches("^\\$2[aby]\\$.*");
    }

    @Test
    void shouldProduceDifferentHashesForSamePassword() {
        String password = "test123";
        String encoded1 = passwordEncoder.encode(password);
        String encoded2 = passwordEncoder.encode(password);

        // BCrypt uses random salt, so hashes should be different
        assertThat(encoded1).isNotEqualTo(encoded2);
        // But both should match the original password
        assertThat(passwordEncoder.matches(password, encoded1)).isTrue();
        assertThat(passwordEncoder.matches(password, encoded2)).isTrue();
    }

    @Test
    void shouldHandleEmptyPassword() {
        String emptyPassword = "";
        String encoded = passwordEncoder.encode(emptyPassword);

        assertThat(passwordEncoder.matches(emptyPassword, encoded)).isTrue();
        assertThat(passwordEncoder.matches("notEmpty", encoded)).isFalse();
    }

    @Test
    void shouldHandleSpecialCharacters() {
        String passwordWithSpecialChars = "p@ssw0rd!#$%";
        String encoded = passwordEncoder.encode(passwordWithSpecialChars);

        assertThat(passwordEncoder.matches(passwordWithSpecialChars, encoded)).isTrue();
    }
}

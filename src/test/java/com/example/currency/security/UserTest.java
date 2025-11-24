package com.example.currency.security;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void shouldCreateUserWithDefaultValues() {
        User user = new User();
        
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getRoles()).isEmpty();
    }

    @Test
    void shouldSetAndGetUsername() {
        User user = new User();
        user.setUsername("testuser");
        
        assertThat(user.getUsername()).isEqualTo("testuser");
    }

    @Test
    void shouldSetAndGetPassword() {
        User user = new User();
        user.setPassword("encrypted_password");
        
        assertThat(user.getPassword()).isEqualTo("encrypted_password");
    }

    @Test
    void shouldSetAndGetEnabled() {
        User user = new User();
        user.setEnabled(false);
        
        assertThat(user.isEnabled()).isFalse();
    }

    @Test
    void shouldSetAndGetCreatedAt() {
        User user = new User();
        Instant now = Instant.now();
        user.setCreatedAt(now);
        
        assertThat(user.getCreatedAt()).isEqualTo(now);
    }

    @Test
    void shouldSetAndGetRoles() {
        User user = new User();
        Role role = new Role();
        role.setId(1L);
        role.setName("ADMIN");
        Set<Role> roles = new HashSet<>();
        roles.add(role);
        user.setRoles(roles);
        
        assertThat(user.getRoles()).hasSize(1);
        assertThat(user.getRoles()).contains(role);
    }

    @Test
    void shouldBeEqualWhenSameId() {
        User user1 = new User();
        User user2 = new User();
        // Both have null id, should be equal
        
        assertThat(user1).isEqualTo(user2);
    }

    @Test
    void shouldHaveProperToString() {
        User user = new User();
        user.setUsername("admin");
        user.setPassword("secret");
        
        String toString = user.toString();
        
        assertThat(toString).contains("admin");
        assertThat(toString).doesNotContain("secret"); // password excluded
        assertThat(toString).doesNotContain("roles"); // roles excluded
    }

    @Test
    void shouldAddMultipleRoles() {
        User user = new User();
        Role adminRole = new Role();
        adminRole.setId(1L);
        adminRole.setName("ADMIN");
        Role userRole = new Role();
        userRole.setId(2L);
        userRole.setName("USER");
        
        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);
        roles.add(userRole);
        user.setRoles(roles);
        
        assertThat(user.getRoles()).hasSize(2);
    }

    @Test
    void shouldAllowDisablingUser() {
        User user = new User();
        user.setEnabled(true);
        assertThat(user.isEnabled()).isTrue();
        
        user.setEnabled(false);
        assertThat(user.isEnabled()).isFalse();
    }
}

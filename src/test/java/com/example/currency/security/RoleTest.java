package com.example.currency.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RoleTest {

    @Test
    void shouldCreateRoleWithDefaultValues() {
        Role role = new Role();
        
        assertThat(role.getId()).isNull();
        assertThat(role.getName()).isNull();
    }

    @Test
    void shouldSetAndGetName() {
        Role role = new Role();
        role.setName("ADMIN");
        
        assertThat(role.getName()).isEqualTo("ADMIN");
    }

    @Test
    void shouldSetAndGetId() {
        Role role = new Role();
        role.setId(1L);
        
        assertThat(role.getId()).isEqualTo(1L);
    }

    @Test
    void shouldBeEqualWhenSameId() {
        Role role1 = new Role();
        role1.setId(1L);
        role1.setName("ADMIN");
        
        Role role2 = new Role();
        role2.setId(1L);
        role2.setName("USER");
        
        assertThat(role1).isEqualTo(role2); // equals by id only
    }

    @Test
    void shouldNotBeEqualWhenDifferentId() {
        Role role1 = new Role();
        role1.setId(1L);
        
        Role role2 = new Role();
        role2.setId(2L);
        
        assertThat(role1).isNotEqualTo(role2);
    }

    @Test
    void shouldHaveProperToString() {
        Role role = new Role();
        role.setId(1L);
        role.setName("PREMIUM_USER");
        
        String toString = role.toString();
        
        assertThat(toString).contains("PREMIUM_USER");
    }

    @Test
    void shouldSupportUserRole() {
        Role role = new Role();
        role.setName("USER");
        
        assertThat(role.getName()).isEqualTo("USER");
    }

    @Test
    void shouldSupportPremiumUserRole() {
        Role role = new Role();
        role.setName("PREMIUM_USER");
        
        assertThat(role.getName()).isEqualTo("PREMIUM_USER");
    }

    @Test
    void shouldSupportAdminRole() {
        Role role = new Role();
        role.setName("ADMIN");
        
        assertThat(role.getName()).isEqualTo("ADMIN");
    }
}

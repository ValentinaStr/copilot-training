package com.example.currency.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.Instant;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldLoadUserByUsername() {
        // Given
        SecurityConfig securityConfig = new SecurityConfig(userRepository);
        UserDetailsService userDetailsService = securityConfig.userDetailsService();

        Role adminRole = new Role();
        adminRole.setId(1L);
        adminRole.setName("ADMIN");

        User user = new User();
        user.setUsername("admin");
        user.setPassword("$2a$10$encrypted");
        user.setEnabled(true);
        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);
        user.setRoles(roles);
        user.setCreatedAt(Instant.now());

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));

        // When
        UserDetails userDetails = userDetailsService.loadUserByUsername("admin");

        // Then
        assertThat(userDetails.getUsername()).isEqualTo("admin");
        assertThat(userDetails.getPassword()).isEqualTo("$2a$10$encrypted");
        assertThat(userDetails.isEnabled()).isTrue();
        assertThat(userDetails.getAuthorities()).hasSize(1);
        assertThat(userDetails.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_ADMIN");
    }

    @Test
    void shouldLoadUserWithMultipleRoles() {
        // Given
        SecurityConfig securityConfig = new SecurityConfig(userRepository);
        UserDetailsService userDetailsService = securityConfig.userDetailsService();

        Role adminRole = new Role();
        adminRole.setId(1L);
        adminRole.setName("ADMIN");
        Role premiumRole = new Role();
        premiumRole.setId(2L);
        premiumRole.setName("PREMIUM_USER");

        User user = new User();
        user.setUsername("superuser");
        user.setPassword("pass");
        user.setEnabled(true);
        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);
        roles.add(premiumRole);
        user.setRoles(roles);

        when(userRepository.findByUsername("superuser")).thenReturn(Optional.of(user));

        // When
        UserDetails userDetails = userDetailsService.loadUserByUsername("superuser");

        // Then
        assertThat(userDetails.getAuthorities()).hasSize(2);
        assertThat(userDetails.getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_PREMIUM_USER");
    }

    @Test
    void shouldThrowExceptionWhenUserNotFound() {
        // Given
        SecurityConfig securityConfig = new SecurityConfig(userRepository);
        UserDetailsService userDetailsService = securityConfig.userDetailsService();

        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("nonexistent"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("User not found: nonexistent");
    }

    @Test
    void shouldLoadDisabledUser() {
        // Given
        SecurityConfig securityConfig = new SecurityConfig(userRepository);
        UserDetailsService userDetailsService = securityConfig.userDetailsService();

        Role userRole = new Role();
        userRole.setName("USER");

        User user = new User();
        user.setUsername("disabled_user");
        user.setPassword("pass");
        user.setEnabled(false);
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);

        when(userRepository.findByUsername("disabled_user")).thenReturn(Optional.of(user));

        // When
        UserDetails userDetails = userDetailsService.loadUserByUsername("disabled_user");

        // Then
        assertThat(userDetails.isEnabled()).isFalse();
    }

    @Test
    void shouldLoadUserWithNoRoles() {
        // Given
        SecurityConfig securityConfig = new SecurityConfig(userRepository);
        UserDetailsService userDetailsService = securityConfig.userDetailsService();

        User user = new User();
        user.setUsername("noroles");
        user.setPassword("pass");
        user.setEnabled(true);
        user.setRoles(new HashSet<>());

        when(userRepository.findByUsername("noroles")).thenReturn(Optional.of(user));

        // When
        UserDetails userDetails = userDetailsService.loadUserByUsername("noroles");

        // Then
        assertThat(userDetails.getAuthorities()).isEmpty();
    }

    @Test
    void shouldPrefixRolesWithROLE() {
        // Given
        SecurityConfig securityConfig = new SecurityConfig(userRepository);
        UserDetailsService userDetailsService = securityConfig.userDetailsService();

        Role customRole = new Role();
        customRole.setName("CUSTOM");

        User user = new User();
        user.setUsername("custom");
        user.setPassword("pass");
        user.setEnabled(true);
        Set<Role> roles = new HashSet<>();
        roles.add(customRole);
        user.setRoles(roles);

        when(userRepository.findByUsername("custom")).thenReturn(Optional.of(user));

        // When
        UserDetails userDetails = userDetailsService.loadUserByUsername("custom");

        // Then
        assertThat(userDetails.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_CUSTOM");
    }
}

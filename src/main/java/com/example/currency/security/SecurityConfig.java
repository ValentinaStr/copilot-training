package com.example.currency.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final UserRepository userRepository;

    public SecurityConfig(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> userRepository.findByUsername(username).
                map(u -> org.springframework.security.core.userdetails.User.
                        withUsername(u.getUsername()).
                        password(u.getPassword()).
                        disabled(!u.isEnabled()).
                        authorities(u.getRoles().stream().
                                map(r -> "ROLE_" + r.getName()).
                                toArray(String[]::new)).
                        build()).
                orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.
            csrf(csrf -> csrf.disable()).
            authorizeHttpRequests(auth -> auth.
                requestMatchers("/v3/api-docs/**", "/swagger-ui/**").permitAll().
                requestMatchers(HttpMethod.GET, "/api/v1/currencies").hasAnyRole("USER","PREMIUM_USER","ADMIN").
                requestMatchers(HttpMethod.GET, "/api/v1/currencies/exchange-rates").hasAnyRole("USER","PREMIUM_USER","ADMIN").
                requestMatchers(HttpMethod.GET, "/api/v1/currencies/trends").hasAnyRole("PREMIUM_USER","ADMIN").
                requestMatchers(HttpMethod.POST, "/api/v1/currencies").hasRole("ADMIN").
                requestMatchers(HttpMethod.POST, "/api/v1/currencies/refresh").hasRole("ADMIN").
                anyRequest().authenticated()
            ).
            httpBasic(basic -> { }).
            formLogin(form -> form.
                defaultSuccessUrl("/api/v1/currencies", true).
                permitAll()).
                logout(logout -> logout.permitAll());
        return http.build();
    }
}

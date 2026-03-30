package com.omni.omniagent.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Fallback security configuration used when OAuth2 client registrations
 * are not present (e.g., in test environments or local development
 * without OAuth2 credentials).
 *
 * Permits all requests — no authentication required.
 */
@Configuration
@EnableWebSecurity
@ConditionalOnExpression("!${spring.security.oauth2-dynamic.enabled:false}")
public class DefaultSecurityConfig {

    @Bean
    public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().permitAll())
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/ws-agent/**", "/api/**"));

        return http.build();
    }
}

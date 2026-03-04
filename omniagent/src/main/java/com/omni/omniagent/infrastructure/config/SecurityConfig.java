package com.omni.omniagent.infrastructure.config;

import com.omni.omniagent.infrastructure.oauth2.OAuth2LoginSuccessHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration with OAuth2/OIDC login.
 *
 * PKCE is enabled automatically by Spring Security 6.x for
 * authorization_code grants when the client is configured as
 * a public or confidential client.
 *
 * This config is only active when OAuth2 client registrations are present
 * (i.e., not in test environments where OAuth2 is excluded).
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "spring.security.oauth2.client.registration.google", name = "client-id")
public class SecurityConfig {

        private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http
                                .authorizeHttpRequests(auth -> auth
                                                // Public endpoints
                                                .requestMatchers(
                                                                "/actuator/**",
                                                                "/ws-chat/**",
                                                                "/api/v1/auth/status",
                                                                "/error")
                                                .permitAll()
                                                // All other requests require authentication
                                                .anyRequest().authenticated())
                                .oauth2Login(oauth2 -> oauth2
                                                .successHandler(oAuth2LoginSuccessHandler))
                                .csrf(csrf -> csrf
                                                // Disable CSRF for WebSocket and API endpoints
                                                .ignoringRequestMatchers("/ws-chat/**", "/api/**"));

                return http.build();
        }
}

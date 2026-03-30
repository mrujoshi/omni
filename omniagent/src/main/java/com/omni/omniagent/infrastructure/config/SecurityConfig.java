package com.omni.omniagent.infrastructure.config;

import com.omni.omniagent.infrastructure.oauth2.OAuth2LoginSuccessHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Spring Security configuration with OAuth2/OIDC login.
 *
 * PKCE is enabled automatically by Spring Security 6.x for
 * authorization_code grants when the client is configured as
 * a public or confidential client.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
@ConditionalOnExpression("${spring.security.oauth2-dynamic.enabled:false}")
public class SecurityConfig {

        private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http
                                .authorizeHttpRequests(auth -> auth
                                                // Public endpoints
                                                .requestMatchers(
                                                                "/actuator/**",
                                                                "/api/v1/auth/status",
                                                                "/api/v1/auth/providers",
                                                                "/error")
                                                .permitAll()
                                                // All other requests require authentication
                                                .anyRequest().authenticated())
                                .oauth2Login(oauth2 -> oauth2
                                                .loginPage("/oauth2/authorization/google")
                                                .successHandler(oAuth2LoginSuccessHandler))
                                .csrf(csrf -> csrf
                                                // Disable CSRF for WebSocket and API endpoints
                                                .ignoringRequestMatchers("/ws-agent/**", "/api/**"))
                                .exceptionHandling(exceptions -> exceptions
                                                .defaultAuthenticationEntryPointFor(
                                                                new org.springframework.security.web.authentication.HttpStatusEntryPoint(org.springframework.http.HttpStatus.UNAUTHORIZED),
                                                                new org.springframework.security.web.util.matcher.AntPathRequestMatcher("/api/**")));

                return http.build();
        }
}

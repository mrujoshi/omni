package com.omni.omniagent.infrastructure.oauth2;

import com.omni.omniagent.application.service.OAuth2AuthenticationService;
import com.omni.omniagent.domain.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Handles successful OAuth2/OIDC logins.
 * Extracts user info and tokens, delegates to the application service
 * for persistence, then redirects to a success endpoint.
 *
 * Only active when OAuth2 client registrations are configured.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnExpression("${spring.security.oauth2-dynamic.enabled:false}")
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final OAuth2AuthenticationService authenticationService;
    private final OAuth2AuthorizedClientService authorizedClientService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        String registrationId = oauthToken.getAuthorizedClientRegistrationId();

        // Extract user info
        OAuth2User oAuth2User = oauthToken.getPrincipal();
        String email = extractEmail(oAuth2User);
        String displayName = extractDisplayName(oAuth2User);

        // Extract tokens from the authorized client
        OAuth2AuthorizedClient authorizedClient = authorizedClientService
                .loadAuthorizedClient(registrationId, oauthToken.getName());

        String accessToken = null;
        String refreshToken = null;
        LocalDateTime expiresAt = null;

        if (authorizedClient != null) {
            OAuth2AccessToken accessTokenObj = authorizedClient.getAccessToken();
            if (accessTokenObj != null) {
                accessToken = accessTokenObj.getTokenValue();
                Instant expiresAtInstant = accessTokenObj.getExpiresAt();
                if (expiresAtInstant != null) {
                    expiresAt = LocalDateTime.ofInstant(expiresAtInstant, ZoneId.systemDefault());
                }
            }

            OAuth2RefreshToken refreshTokenObj = authorizedClient.getRefreshToken();
            if (refreshTokenObj != null) {
                refreshToken = refreshTokenObj.getTokenValue();
            }
        }

        // Delegate to application service
        User user = authenticationService.processOAuth2Login(
                email, displayName, registrationId, email,
                accessToken, refreshToken, expiresAt);

        log.info("OAuth2 login success: user={}, provider={}", user.getId(), registrationId);

        // Redirect to frontend application
        response.sendRedirect(frontendUrl);
    }

    private String extractEmail(OAuth2User oAuth2User) {
        // OIDC users have an email claim
        if (oAuth2User instanceof OidcUser oidcUser) {
            String email = oidcUser.getEmail();
            if (email != null)
                return email;
        }

        // Fallback: try standard attribute names
        Object email = oAuth2User.getAttribute("email");
        if (email != null)
            return email.toString();

        // Microsoft uses "preferred_username" for email
        Object preferredUsername = oAuth2User.getAttribute("preferred_username");
        if (preferredUsername != null)
            return preferredUsername.toString();

        throw new IllegalStateException("Could not extract email from OAuth2 user attributes: "
                + oAuth2User.getAttributes().keySet());
    }

    private String extractDisplayName(OAuth2User oAuth2User) {
        if (oAuth2User instanceof OidcUser oidcUser) {
            String name = oidcUser.getFullName();
            if (name != null)
                return name;
        }

        Object name = oAuth2User.getAttribute("name");
        if (name != null)
            return name.toString();

        return null;
    }
}

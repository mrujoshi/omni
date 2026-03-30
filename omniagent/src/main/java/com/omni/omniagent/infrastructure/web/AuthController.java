package com.omni.omniagent.infrastructure.web;

import com.omni.omniagent.domain.repository.MailProviderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for authentication-related endpoints.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final MailProviderRepository mailProviderRepository;

    /**
     * Returns the currently authenticated user's information.
     * Requires an active OAuth2 session.
     */
    @GetMapping("/me")
    public Map<String, Object> getCurrentUser(@AuthenticationPrincipal OAuth2User principal) {
        Map<String, Object> userInfo = new HashMap<>();

        if (principal == null) {
            userInfo.put("authenticated", false);
            return userInfo;
        }

        userInfo.put("authenticated", true);
        userInfo.put("name", principal.getAttribute("name"));

        // Extract email from various attribute names
        String email = null;
        if (principal instanceof OidcUser oidcUser) {
            email = oidcUser.getEmail();
        }
        if (email == null) {
            email = principal.getAttribute("email");
        }
        if (email == null) {
            email = principal.getAttribute("preferred_username");
        }
        userInfo.put("email", email);

        // Include provider-specific attributes
        userInfo.put("attributes", principal.getAttributes());

        return userInfo;
    }

    /**
     * Returns the authentication status. This endpoint is publicly accessible.
     */
    @GetMapping("/status")
    public Map<String, Object> getAuthStatus(@AuthenticationPrincipal OAuth2User principal) {
        Map<String, Object> status = new HashMap<>();
        status.put("authenticated", principal != null);

        if (principal != null) {
            String email = null;
            if (principal instanceof OidcUser oidcUser) {
                email = oidcUser.getEmail();
            }
            if (email == null) {
                email = principal.getAttribute("email");
            }
            if (email == null) {
                email = principal.getAttribute("preferred_username");
            }
            status.put("email", email);
        }

        return status;
    }

    /**
     * Returns the list of available mail providers.
     */
    @GetMapping("/providers")
    public java.util.List<String> getProviders() {
        return mailProviderRepository.findAll().stream()
                .map(com.omni.omniagent.domain.model.MailProvider::getId)
                .toList();
    }
}

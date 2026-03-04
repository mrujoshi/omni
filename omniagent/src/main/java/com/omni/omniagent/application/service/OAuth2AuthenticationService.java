package com.omni.omniagent.application.service;

import com.omni.omniagent.domain.model.AuditLog;
import com.omni.omniagent.domain.model.User;
import com.omni.omniagent.domain.port.AuthenticationPort;
import com.omni.omniagent.domain.port.TokenStoragePort;
import com.omni.omniagent.domain.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Application-layer use case that orchestrates the OAuth2 login flow:
 * 1. Find or create the user via {@link AuthenticationPort}
 * 2. Persist encrypted tokens via {@link TokenStoragePort}
 * 3. Log the authentication event for audit compliance
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OAuth2AuthenticationService {

    private final AuthenticationPort authenticationPort;
    private final TokenStoragePort tokenStoragePort;
    private final AuditLogRepository auditLogRepository;

    /**
     * Processes a successful OAuth2 login.
     *
     * @param email         user's email from the identity provider
     * @param displayName   user's display name from the identity provider
     * @param provider      OAuth2 provider identifier (e.g. "google", "microsoft")
     * @param providerEmail the email reported by the OAuth2 provider
     * @param accessToken   the OAuth2 access token
     * @param refreshToken  the OAuth2 refresh token
     * @param expiresAt     when the access token expires (nullable)
     * @return the persisted User entity
     */
    @Transactional
    public User processOAuth2Login(String email, String displayName, String provider,
            String providerEmail, String accessToken,
            String refreshToken, LocalDateTime expiresAt) {

        log.info("Processing OAuth2 login for email={} provider={}", email, provider);

        // 1. Find or create the user
        User user = authenticationPort.findOrCreateUser(email, displayName);

        // 2. Persist encrypted tokens
        tokenStoragePort.storeTokens(user, provider, providerEmail,
                accessToken, refreshToken, expiresAt);

        // 3. Audit log
        AuditLog auditLog = new AuditLog();
        auditLog.setUserId(user.getId());
        auditLog.setActionType("OAUTH2_LOGIN");
        auditLog.setDetails("Provider: " + provider + ", Email: " + providerEmail);
        auditLog.setSuccess(true);
        auditLogRepository.save(auditLog);

        log.info("OAuth2 login complete for user={} provider={}", user.getId(), provider);
        return user;
    }
}

package com.omni.omniagent.domain.port;

import com.omni.omniagent.domain.model.User;

import java.time.LocalDateTime;

/**
 * Domain port for securely storing and retrieving OAuth tokens.
 * Implementations handle encryption and persistence details.
 */
public interface TokenStoragePort {

    /**
     * Stores (or updates) OAuth tokens for a user's external account.
     *
     * @param user          the authenticated user
     * @param provider      provider identifier (e.g. "google", "microsoft")
     * @param providerEmail the email address from the provider
     * @param accessToken   the OAuth2 access token (plaintext — adapter encrypts)
     * @param refreshToken  the OAuth2 refresh token (plaintext — adapter encrypts)
     * @param expiresAt     when the access token expires (nullable)
     */
    void storeTokens(User user, String provider, String providerEmail,
            String accessToken, String refreshToken, LocalDateTime expiresAt);
}

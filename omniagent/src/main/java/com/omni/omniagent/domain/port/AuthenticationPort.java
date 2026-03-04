package com.omni.omniagent.domain.port;

import com.omni.omniagent.domain.model.User;

/**
 * Domain port for authentication operations.
 * Infrastructure adapters implement this to decouple the domain
 * from any specific authentication mechanism (OAuth2, SAML, etc.).
 */
public interface AuthenticationPort {

    /**
     * Finds an existing user by email or creates a new one.
     *
     * @param email       the user's email address (unique identifier)
     * @param displayName the user's display name from the identity provider
     * @return the persisted User entity
     */
    User findOrCreateUser(String email, String displayName);
}

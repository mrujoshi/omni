package com.omni.omniagent.domain.exception;

/**
 * Thrown when an OAuth token (Google/Outlook) has expired or been revoked.
 * Carries the userId for structured error logging.
 */
public class OAuthTokenException extends RuntimeException {

    private final String userId;

    public OAuthTokenException(String userId, String message) {
        super(message);
        this.userId = userId;
    }

    public OAuthTokenException(String userId, String message, Throwable cause) {
        super(message, cause);
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }
}

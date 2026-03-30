package com.omni.omniagent.domain.exception;

/**
 * Thrown when the internal rate limiter rejects a request.
 */
public class RateLimitExceededException extends RuntimeException {

    private final String userId;

    public RateLimitExceededException(String userId) {
        super("Rate limit exceeded for user: " + userId);
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }
}

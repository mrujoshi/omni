package com.omni.omniagent.infrastructure.web;

import com.omni.omniagent.domain.exception.OAuthTokenException;
import com.omni.omniagent.domain.exception.RateLimitExceededException;
import com.omni.omniagent.infrastructure.web.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.reactive.function.client.WebClientResponseException;

/**
 * Global exception handler that translates backend exceptions
 * into structured, machine-readable error responses for the UI.
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * OAuth token expired or revoked.
     * Tells the frontend to redirect the user to the login flow.
     */
    @ExceptionHandler(OAuthTokenException.class)
    public ResponseEntity<ErrorResponse> handleAuthError(OAuthTokenException ex) {
        log.error("CRITICAL: OAuth expired for user {}. Reason: {}", ex.getUserId(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponse.builder()
                        .code("REAUTH_REQUIRED")
                        .message("Your Google/Outlook session expired. Please log in again.")
                        .build());
    }

    /**
     * Internal rate limit exceeded (Bucket4j).
     */
    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleRateLimit(RateLimitExceededException ex) {
        log.warn("Rate limit exceeded for user: {}", ex.getUserId());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ErrorResponse.builder()
                        .code("RATE_LIMITED")
                        .message("You're sending requests too fast. Please wait a few seconds.")
                        .build());
    }

    /**
     * External provider (OpenAI/Google) rate limit hit.
     * We report it as a 503 so the user knows it's not their fault.
     */
    @ExceptionHandler(WebClientResponseException.TooManyRequests.class)
    public ResponseEntity<ErrorResponse> handleProviderRateLimit(WebClientResponseException.TooManyRequests ex) {
        log.warn("External API (OpenAI/Google) rate limit hit. Throttling outbound requests. Details: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ErrorResponse.builder()
                        .code("PROVIDER_THROTTLED")
                        .message("We're experiencing high demand. Please try again in 30 seconds.")
                        .build());
    }

    /**
     * Catch-all for any unhandled exceptions.
     * Prevents stack traces from leaking to the client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericError(Exception ex) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.builder()
                        .code("INTERNAL_ERROR")
                        .message("Something went wrong. Our team has been notified.")
                        .build());
    }
}

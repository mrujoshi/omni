package com.omni.omniagent.infrastructure;

import com.omni.omniagent.domain.exception.OAuthTokenException;
import com.omni.omniagent.infrastructure.web.GlobalExceptionHandler;
import com.omni.omniagent.infrastructure.web.dto.ErrorResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD Test: Verifies the GlobalExceptionHandler translates
 * domain exceptions into correct HTTP status codes and error codes.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("Stale key test: OAuthTokenException → 401 REAUTH_REQUIRED")
    void shouldReturn401WithReauthCodeWhenOAuthExpires() {
        OAuthTokenException ex = new OAuthTokenException("user-123", "Token expired");

        ResponseEntity<ErrorResponse> response = handler.handleAuthError(ex);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("REAUTH_REQUIRED", response.getBody().getCode());
        assertTrue(response.getBody().getMessage().toLowerCase().contains("session expired")
                || response.getBody().getMessage().toLowerCase().contains("log in"));
    }

    @Test
    @DisplayName("Generic exception → 500 INTERNAL_ERROR (no stack trace leak)")
    void shouldReturn500WithInternalErrorCodeForGenericException() {
        Exception ex = new RuntimeException("Something broke badly");

        ResponseEntity<ErrorResponse> response = handler.handleGenericError(ex);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INTERNAL_ERROR", response.getBody().getCode());
        // Must NOT contain the actual exception message (security)
        assertFalse(response.getBody().getMessage().contains("Something broke badly"));
    }
}

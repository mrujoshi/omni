package com.omni.omniagent.infrastructure.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Standardized error response DTO for all API errors.
 * The 'code' field is machine-readable (e.g. REAUTH_REQUIRED, RATE_LIMITED)
 * and the 'message' field is human-readable for UI display.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {
    private String code;
    private String message;
    @Builder.Default
    private String timestamp = Instant.now().toString();
}

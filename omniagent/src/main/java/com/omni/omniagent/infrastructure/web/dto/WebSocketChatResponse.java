package com.omni.omniagent.infrastructure.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for outgoing WebSocket chat responses.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketChatResponse {
    private String role;
    private String content;
    private String status; // IDLE, THINKING, EXECUTING, READY, ERROR
    private String message;
    private String finalResponse;
    private String errorCode; // RATE_LIMITED, REAUTH_REQUIRED, PROVIDER_THROTTLED, INTERNAL_ERROR
}

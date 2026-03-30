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
    private String status; // IDLE, THINKING, EXECUTING, READY
    private String message;
    private String finalResponse;
}

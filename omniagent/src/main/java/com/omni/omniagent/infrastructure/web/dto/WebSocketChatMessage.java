package com.omni.omniagent.infrastructure.web.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for incoming WebSocket chat messages.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketChatMessage {
    private String content;
    private String sessionId;
}

package com.omni.omniagent.infrastructure.web.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for chat responses.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {
    private String response;
}

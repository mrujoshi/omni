package com.omni.omniagent.infrastructure.web;

import com.omni.omniagent.infrastructure.web.dto.ChatRequest;
import com.omni.omniagent.infrastructure.web.dto.ChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for AI chat interactions.
 */
@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatClient chatClient;

    /**
     * Sends a message to the AI assistant and returns its response.
     */
    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String answer = chatClient.prompt()
                .user(request.getMessage())
                .call()
                .content();

        return new ChatResponse(answer);
    }
}

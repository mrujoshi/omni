package com.omni.omniagent.infrastructure.web;

import com.omni.omniagent.infrastructure.web.dto.WebSocketChatMessage;
import com.omni.omniagent.infrastructure.web.dto.WebSocketChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * WebSocket controller for real-time AI chat.
 * Handles incoming messages and streams status/responses back to the user.
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class WebSocketChatController {

    private final ChatClient chatClient;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat/{sessionId}")
    public void handleChat(WebSocketChatMessage message,
                           @org.springframework.messaging.handler.annotation.DestinationVariable String sessionId,
                           Principal principal) {

        // Spring injects the STOMP session's Principal here, which is the OAuth2 Authentication.
        // This handler and everything it calls synchronously (chatClient, advisors, PersistentChatMemory)
        // run on the SAME clientInboundChannel thread, so populating SecurityContextHolder here is sufficient.
        if (principal instanceof Authentication auth) {
            SecurityContext ctx = SecurityContextHolder.createEmptyContext();
            ctx.setAuthentication(auth);
            SecurityContextHolder.setContext(ctx);
            log.debug("Security context set for WebSocket thread, user: {}", auth.getName());
        } else {
            log.warn("WebSocket principal is not an Authentication instance: {}", principal);
        }

        String user = (principal != null) ? principal.getName() : "anonymous";
        String destination = "/topic/progress/" + sessionId;

        log.info("Received message for session {} from user {}: {}", sessionId, user, message.getContent());

        // Send Initial Thinking Status
        messagingTemplate.convertAndSend(destination,
            WebSocketChatResponse.builder()
                .status("THINKING")
                .message("OmniAgent is processing your request...")
                .build());

        try {
            // Process with AI; PersistentChatMemory will read SecurityContextHolder on this same thread.
            String response = chatClient.prompt()
                    .user(message.getContent())
                    .advisors(advisorSpec -> advisorSpec.param("chat_memory_conversation_id", sessionId))
                    .call()
                    .content();

            // Send Final Response
            messagingTemplate.convertAndSend(destination,
                WebSocketChatResponse.builder()
                    .role("assistant")
                    .status("READY")
                    .finalResponse(response)
                    .build());

        } catch (Exception e) {
            log.error("Error processing AI chat", e);
            messagingTemplate.convertAndSend(destination,
                WebSocketChatResponse.builder()
                    .role("assistant")
                    .status("READY")
                    .finalResponse("I'm sorry, I encountered an error while processing your request.")
                    .build());
        } finally {
            // Clean up so pooled threads don't leak security context between requests.
            SecurityContextHolder.clearContext();
        }
    }
}

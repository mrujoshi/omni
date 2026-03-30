package com.omni.omniagent.infrastructure.web;

import com.omni.omniagent.application.service.AiResponseProcessor;
import com.omni.omniagent.infrastructure.security.RateLimitInterceptor;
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
 *
 * Includes rate limiting (via shared Bucket4j buckets) and AI refusal detection.
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class WebSocketChatController {

    private final ChatClient chatClient;
    private final SimpMessagingTemplate messagingTemplate;
    private final RateLimitInterceptor rateLimitInterceptor;
    private final AiResponseProcessor aiResponseProcessor;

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

        // ── Rate Limiting ──────────────────────────────────────────────────
        if (!rateLimitInterceptor.tryConsume(user)) {
            log.warn("RATE_LIMIT_EXCEEDED (WebSocket): User {} exceeded the rate limit", user);
            messagingTemplate.convertAndSend(destination,
                WebSocketChatResponse.builder()
                    .role("assistant")
                    .status("ERROR")
                    .errorCode("RATE_LIMITED")
                    .message("You're sending messages too fast. Please wait a few seconds.")
                    .build());
            return;
        }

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

            // ── AI Refusal Detection ───────────────────────────────────────
            response = aiResponseProcessor.processResponse(response);

            // Send Final Response
            messagingTemplate.convertAndSend(destination,
                WebSocketChatResponse.builder()
                    .role("assistant")
                    .status("READY")
                    .finalResponse(response)
                    .build());

        } catch (Exception e) {
            log.error("Error processing AI chat", e);

            // ── Detect OAuth expiry from upstream errors ────────────────────
            String errorCode = "INTERNAL_ERROR";
            String errorMessage = "I'm sorry, I encountered an error while processing your request.";

            if (isAuthError(e)) {
                errorCode = "REAUTH_REQUIRED";
                errorMessage = "Your Google/Outlook session expired. Please log in again.";
                log.error("CRITICAL: OAuth expired for user {} during WebSocket chat", user);
            } else if (isProviderThrottle(e)) {
                errorCode = "PROVIDER_THROTTLED";
                errorMessage = "We're experiencing high demand. Please try again in 30 seconds.";
                log.warn("External API rate limit hit during WebSocket chat for user {}", user);
            }

            messagingTemplate.convertAndSend(destination,
                WebSocketChatResponse.builder()
                    .role("assistant")
                    .status("ERROR")
                    .errorCode(errorCode)
                    .message(errorMessage)
                    .finalResponse(errorMessage)
                    .build());
        } finally {
            // Clean up so pooled threads don't leak security context between requests.
            SecurityContextHolder.clearContext();
        }
    }

    /**
     * Detect 401-class errors that indicate an OAuth token has expired.
     */
    private boolean isAuthError(Throwable e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        if (msg.contains("401") || msg.contains("unauthorized") || msg.contains("token expired")
                || msg.contains("invalid_grant") || msg.contains("token has been revoked")) {
            return true;
        }
        // Check cause chain
        return e.getCause() != null && e.getCause() != e && isAuthError(e.getCause());
    }

    /**
     * Detect 429-class errors from upstream providers (OpenAI, Google).
     */
    private boolean isProviderThrottle(Throwable e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        if (msg.contains("429") || msg.contains("rate limit") || msg.contains("too many requests")
                || msg.contains("quota exceeded")) {
            return true;
        }
        return e.getCause() != null && e.getCause() != e && isProviderThrottle(e.getCause());
    }
}

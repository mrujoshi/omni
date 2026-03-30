package com.omni.omniagent.infrastructure.web;

import com.omni.omniagent.domain.model.Conversation;
import com.omni.omniagent.domain.model.Message;
import com.omni.omniagent.domain.model.User;
import com.omni.omniagent.domain.repository.ConversationRepository;
import com.omni.omniagent.domain.repository.MessageRepository;
import com.omni.omniagent.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/**
 * REST controller for managing conversation history.
 * Supports listing (last 30 days), creating, and deleting conversations.
 */
@RestController
@RequestMapping("/api/v1/conversations")
@RequiredArgsConstructor
@Slf4j
public class ConversationController {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    /**
     * List all conversations for the authenticated user within the last 30 days.
     */
    @GetMapping
    public ResponseEntity<List<ConversationSummary>> listConversations(
            @AuthenticationPrincipal OAuth2User principal) {

        User user = resolveUser(principal);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);
        List<Conversation> conversations =
                conversationRepository.findByUserIdAndUpdatedAtAfterOrderByUpdatedAtDesc(user.getId(), cutoff);

        List<ConversationSummary> summaries = conversations.stream()
                .map(c -> new ConversationSummary(
                        c.getId().toString(),
                        c.getTitle(),
                        c.getCreatedAt().toString(),
                        c.getUpdatedAt().toString(),
                        conversationRepository.countUserMessages(c.getId())))
                .toList();

        return ResponseEntity.ok(summaries);
    }

    /**
     * Create a new conversation.
     */
    @PostMapping
    public ResponseEntity<Map<String, String>> createConversation(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody(required = false) Map<String, String> body) {

        User user = resolveUser(principal);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String title = (body != null && body.containsKey("title"))
                ? body.get("title")
                : "New Conversation";

        Conversation conversation = new Conversation();
        conversation.setUser(user);
        conversation.setTitle(title);
        conversationRepository.save(conversation);

        log.info("Created conversation {} for user {}", conversation.getId(), user.getEmail());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", conversation.getId().toString(), "title", conversation.getTitle()));
    }

    /**
     * Delete a conversation and all its messages (cascade).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConversation(
            @PathVariable UUID id,
            @AuthenticationPrincipal OAuth2User principal) {

        User user = resolveUser(principal);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Optional<Conversation> optConv = conversationRepository.findById(id);
        if (optConv.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Conversation conversation = optConv.get();
        // Security: Ensure the conversation belongs to the authenticated user
        if (!conversation.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        conversationRepository.delete(conversation);
        log.info("Deleted conversation {} for user {}", id, user.getEmail());

        return ResponseEntity.noContent().build();
    }

    /**
     * Fetch messages for a specific conversation.
     */
    @GetMapping("/{id}/messages")
    public ResponseEntity<List<MessageDto>> getMessages(
            @PathVariable UUID id,
            @AuthenticationPrincipal OAuth2User principal) {

        User user = resolveUser(principal);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Optional<Conversation> optConv = conversationRepository.findById(id);
        if (optConv.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Conversation conversation = optConv.get();
        if (!conversation.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtAsc(id);
        List<MessageDto> dtos = messages.stream()
                .filter(m -> m.getRole().name().equals("USER") || m.getRole().name().equals("ASSISTANT"))
                .map(m -> new MessageDto(
                        m.getRole().name().toLowerCase(),
                        m.getContent(),
                        m.getCreatedAt().toString()))
                .toList();

        return ResponseEntity.ok(dtos);
    }

    private User resolveUser(OAuth2User principal) {
        if (principal == null) return null;

        String email = null;
        if (principal instanceof OidcUser oidcUser) {
            email = oidcUser.getEmail();
        }
        if (email == null) {
            email = principal.getAttribute("email");
        }
        if (email == null) {
            email = principal.getAttribute("preferred_username");
        }
        if (email == null) return null;

        return userRepository.findByEmail(email).orElse(null);
    }

    /**
     * Summary DTO for the sidebar list.
     */
    public record ConversationSummary(
            String id,
            String title,
            String createdAt,
            String updatedAt,
            long messageCount) {}

    /**
     * DTO for individual messages.
     */
    public record MessageDto(
            String role,
            String content,
            String createdAt) {}
}

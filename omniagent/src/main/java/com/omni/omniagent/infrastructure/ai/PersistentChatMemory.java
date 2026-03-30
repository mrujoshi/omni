package com.omni.omniagent.infrastructure.ai;

import com.omni.omniagent.domain.model.Conversation;
import com.omni.omniagent.domain.model.Message;
import com.omni.omniagent.domain.model.MessageRole;
import com.omni.omniagent.domain.model.User;
import com.omni.omniagent.domain.repository.ConversationRepository;
import com.omni.omniagent.domain.repository.MessageRepository;
import com.omni.omniagent.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.UUID;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Database-backed implementation of Spring AI ChatMemory.
 * Persists conversation history to the "messages" table.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PersistentChatMemory implements ChatMemory {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void add(String conversationId, List<org.springframework.ai.chat.messages.Message> messages) {
        log.debug("Adding {} messages to conversation {}", messages.size(), conversationId);

        UUID convUuid = resolveConversationId(conversationId);
        Conversation conversation = conversationRepository.findById(convUuid)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found: " + convUuid));

        for (org.springframework.ai.chat.messages.Message message : messages) {
            Message entity = new Message();
            entity.setConversation(conversation);
            entity.setContent(message.getText());
            entity.setRole(mapToDomainRole(message.getMessageType()));

            if (message instanceof ToolResponseMessage toolMsg) {
                if (!toolMsg.getResponses().isEmpty()) {
                    entity.setToolCallId(toolMsg.getResponses().get(0).id());
                }
            }

            messageRepository.save(entity);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<org.springframework.ai.chat.messages.Message> get(String conversationId, int lastN) {
        log.debug("Retrieving last {} messages for conversation {}", lastN, conversationId);

        UUID convUuid = resolveConversationId(conversationId);
        Pageable pageable = PageRequest.of(0, lastN, Sort.by("createdAt").descending());

        List<Message> entities = messageRepository.findByConversationId(convUuid, pageable);

        List<Message> chronologicalEntities = new ArrayList<>(entities);
        Collections.reverse(chronologicalEntities);

        return chronologicalEntities.stream()
                .map(this::mapToSpringAiMessage)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void clear(String conversationId) {
        log.info("Clearing chat memory for conversation {}", conversationId);
        UUID convUuid = resolveConversationId(conversationId);
        messageRepository.deleteByConversationId(convUuid);
    }

    private UUID resolveConversationId(String conversationId) {
        if (conversationId == null || conversationId.trim().isEmpty() || "default".equalsIgnoreCase(conversationId)) {
            return getOrCreateDefaultConversation();
        }
        try {
            return UUID.fromString(conversationId);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid UUID format for conversationId: {}. Falling back to default.", conversationId);
            return getOrCreateDefaultConversation();
        }
    }

    private UUID getOrCreateDefaultConversation() {
        String email = getAuthenticatedUserEmail();
        if (email == null || email.isBlank()) {
            throw new IllegalStateException(
                    "No authenticated user found in SecurityContext. " +
                    "Ensure the WebSocket CONNECT frame carries a valid session/token.");
        }
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found for email: " + email));

        List<Conversation> existing = conversationRepository.findByUserIdOrderByUpdatedAtDesc(user.getId());
        if (!existing.isEmpty()) {
            return existing.get(0).getId();
        }

        Conversation defaultConv = new Conversation();
        defaultConv.setUser(user);
        defaultConv.setTitle("Default Conversation");
        return conversationRepository.save(defaultConv).getId();
    }

    private String getAuthenticatedUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            log.warn("No authenticated user found in SecurityContext.");
            return null;
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof OidcUser oidcUser) {
            return oidcUser.getEmail();
        } else if (principal instanceof OAuth2User oauth2User) {
            String email = oauth2User.getAttribute("email");
            if (email == null) {
                email = oauth2User.getAttribute("preferred_username");
            }
            return email;
        } else if (principal instanceof UserDetails ud) {
            return ud.getUsername();
        } else if (principal instanceof String s) {
            return s;
        }

        log.warn("Could not extract email from principal: {}", principal);
        return principal.toString();
    }

    private MessageRole mapToDomainRole(MessageType type) {
        return switch (type) {
            case USER -> MessageRole.USER;
            case ASSISTANT -> MessageRole.ASSISTANT;
            case TOOL -> MessageRole.TOOL;
            case SYSTEM -> MessageRole.SYSTEM;
        };
    }

    private org.springframework.ai.chat.messages.Message mapToSpringAiMessage(Message entity) {
        return switch (entity.getRole()) {
            case USER -> new UserMessage(entity.getContent());
            case ASSISTANT -> new AssistantMessage(entity.getContent());
            case TOOL -> new ToolResponseMessage(
                    List.of(new ToolResponseMessage.ToolResponse(entity.getToolCallId(), null, entity.getContent())),
                    Collections.emptyMap());
            case SYSTEM -> new SystemMessage(entity.getContent());
        };
    }
}

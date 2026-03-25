package com.omni.omniagent.infrastructure.ai;

import com.omni.omniagent.domain.model.Conversation;
import com.omni.omniagent.domain.model.Message;
import com.omni.omniagent.domain.model.MessageRole;
import com.omni.omniagent.domain.model.User;
import com.omni.omniagent.domain.repository.ConversationRepository;
import com.omni.omniagent.domain.repository.MessageRepository;
import com.omni.omniagent.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@DataJpaTest
@ActiveProfiles("test")
class PersistentChatMemoryTest {

    @Autowired private MessageRepository messageRepository;
    @Autowired private ConversationRepository conversationRepository;
    @Autowired private UserRepository userRepository;

    private PersistentChatMemory chatMemory;
    private UUID conversationId;

    @BeforeEach
    void setUp() {
        chatMemory = new PersistentChatMemory(messageRepository, conversationRepository, userRepository);
        
        // Setup a user and conversation for testing
        User user = new User();
        user.setEmail("test@example.com");
        user = userRepository.save(user);

        Conversation conversation = new Conversation();
        conversation.setUser(user);
        conversation = conversationRepository.save(conversation);
        conversationId = conversation.getId();
    }

    @Test
    void shouldRetrieveOnlyLastNMessages() throws InterruptedException {
        // Arrange: Save 12 messages
        for (int i = 0; i < 12; i++) {
            chatMemory.add(conversationId.toString(), List.of(new UserMessage("Message " + i)));
            // Tiny sleep to ensure unique timestamps for sorting
            Thread.sleep(10); 
        }

        // Act
        List<org.springframework.ai.chat.messages.Message> history = chatMemory.get(conversationId.toString(), 10);

        // Assert
        assertEquals(10, history.size());
        assertEquals("Message 2", history.get(0).getText()); // Window should show 2 through 11
        assertEquals("Message 11", history.get(9).getText());
    }

    @Test
    void shouldPersistToolCallId() {
        // Arrange
        String toolCallId = "call-123";
        ToolResponseMessage toolMsg = new ToolResponseMessage(
            List.of(new ToolResponseMessage.ToolResponse(toolCallId, null, "Tool result")), 
            Collections.emptyMap());

        // Act
        chatMemory.add(conversationId.toString(), List.of(toolMsg));
        List<org.springframework.ai.chat.messages.Message> history = chatMemory.get(conversationId.toString(), 1);

        // Assert
        assertEquals(1, history.size());
        assertTrue(history.get(0) instanceof ToolResponseMessage);
        ToolResponseMessage retrieved = (ToolResponseMessage) history.get(0);
        assertEquals(toolCallId, retrieved.getResponses().get(0).id());
        
        // Verify in DB directly
        List<Message> entities = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        assertEquals(1, entities.size());
        assertEquals(MessageRole.TOOL, entities.get(0).getRole());
        assertEquals(toolCallId, entities.get(0).getToolCallId());
    }

    @Test
    void shouldClearHistory() {
        // Arrange
        chatMemory.add(conversationId.toString(), List.of(new UserMessage("Hello")));
        
        // Act
        chatMemory.clear(conversationId.toString());
        List<org.springframework.ai.chat.messages.Message> history = chatMemory.get(conversationId.toString(), 10);

        // Assert
        assertTrue(history.isEmpty());
    }

    @Test
    void shouldHandleDefaultConversationId() {
        // Arrange: Mock security context
        String email = "test@example.com";
        org.springframework.security.core.Authentication auth = org.mockito.Mockito.mock(org.springframework.security.core.Authentication.class);
        org.mockito.Mockito.when(auth.isAuthenticated()).thenReturn(true);
        org.mockito.Mockito.when(auth.getPrincipal()).thenReturn(email);
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);

        try {
            // Act
            chatMemory.add("default", List.of(new UserMessage("Default test")));
            List<org.springframework.ai.chat.messages.Message> history = chatMemory.get("default", 10);

            // Assert
            assertEquals(1, history.size());
            assertEquals("Default test", history.get(0).getText());
            
            // Verify it was correctly mapped to the existing conversation for this user
            List<Conversation> convs = conversationRepository.findByUserIdOrderByUpdatedAtDesc(
                userRepository.findByEmail(email).get().getId()
            );
            assertTrue(convs.size() >= 1);
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }
}

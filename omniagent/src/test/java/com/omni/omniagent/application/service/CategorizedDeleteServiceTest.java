package com.omni.omniagent.application.service;

import com.omni.omniagent.application.dto.CategorizationResponse;
import com.omni.omniagent.application.dto.CategoryGroup;
import com.omni.omniagent.application.dto.EmailCategoryAssignment;
import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.model.SearchCriteria;
import com.omni.omniagent.domain.port.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategorizedDeleteServiceTest {

    @Mock
    private EmailService emailService;
    @Mock
    private ChatModel chatModel;

    private CategorizedDeleteService service;

    @BeforeEach
    void setUp() {
        service = new CategorizedDeleteService(emailService, chatModel);
    }

    @Test
    void shouldGroupEmailsByCategory() {
        // Arrange: Mock emails from sender
        EmailMessage promo = EmailMessage.builder()
                .id("1")
                .subject("50% off sale")
                .snippet("Don't miss out on this deal")
                .build();
        EmailMessage order = EmailMessage.builder()
                .id("2")
                .subject("Your order has shipped")
                .snippet("Track your package here")
                .build();

        when(emailService.searchEmails(any(SearchCriteria.class))).thenReturn(List.of(promo, order));

        // Mock LLM response
        String jsonResponse = """
                {
                  "assignments": [
                    {"messageId": "1", "category": "Promotions"},
                    {"messageId": "2", "category": "Order Updates"}
                  ]
                }
                """;
        
        ChatResponse mockChatResponse = mock(ChatResponse.class);
        Generation mockGeneration = mock(Generation.class);
        org.springframework.ai.chat.metadata.ChatResponseMetadata mockMetadata = mock(org.springframework.ai.chat.metadata.ChatResponseMetadata.class);
        
        when(chatModel.call(any(Prompt.class))).thenReturn(mockChatResponse);
        when(mockChatResponse.getResult()).thenReturn(mockGeneration);
        when(mockGeneration.getOutput()).thenReturn(new org.springframework.ai.chat.messages.AssistantMessage(jsonResponse));

        // Act
        List<CategoryGroup> result = service.getCategorizedEmails("sender@example.com");

        // Assert
        assertEquals(2, result.size());
        
        CategoryGroup promoGroup = result.stream()
                .filter(g -> g.categoryName().equals("Promotions"))
                .findFirst().orElseThrow();
        assertEquals(1, promoGroup.count());
        assertEquals("1", promoGroup.emails().get(0).id());

        CategoryGroup orderGroup = result.stream()
                .filter(g -> g.categoryName().equals("Order Updates"))
                .findFirst().orElseThrow();
        assertEquals(1, orderGroup.count());
        assertEquals("2", orderGroup.emails().get(0).id());
    }

    @Test
    void shouldBatchDeleteSelectedEmails() {
        // Arrange
        List<String> ids = List.of("1", "2", "3");

        // Act
        service.deleteEmails(ids);

        // Assert
        verify(emailService).batchDelete(ids);
    }
}

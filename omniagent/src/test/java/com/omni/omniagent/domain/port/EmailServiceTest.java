package com.omni.omniagent.domain.port;

import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.service.EmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * TDD Test cases for EmailService implementation.
 */
class EmailServiceTest {

    private EmailService emailService;
    private MailProvider mailProvider;

    @BeforeEach
    void setUp() {
        mailProvider = Mockito.mock(MailProvider.class);
        emailService = new EmailServiceImpl(Collections.singletonList(mailProvider));
    }

    @Test
    void shouldFetchInbox() {
        // Given
        EmailMessage msg = EmailMessage.builder()
                .id("1")
                .subject("Test Subject")
                .from("sender@example.com")
                .build();
        when(mailProvider.fetchInbox(anyString(), anyInt())).thenReturn(List.of(msg));

        // When
        List<EmailMessage> result = emailService.fetchInbox(10);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Test Subject", result.get(0).getSubject());
    }

    @Test
    void shouldSearchEmails() {
        // Given
        EmailMessage msg = EmailMessage.builder()
                .id("2")
                .subject("Search Result")
                .build();
        when(mailProvider.searchEmails(anyString(), anyString())).thenReturn(List.of(msg));

        // When
        List<EmailMessage> result = emailService.searchEmails("query");

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Search Result", result.get(0).getSubject());
    }

    @Test
    void shouldCreateDraft() {
        // Given
        EmailMessage draft = EmailMessage.builder()
                .id("draft_123")
                .to(List.of("recipient@example.com"))
                .body("Hello")
                .build();
        when(mailProvider.createDraft(anyString(), anyString(), anyString())).thenReturn(draft);

        // When
        EmailMessage result = emailService.createDraft("recipient@example.com", "Hello");

        // Then
        assertNotNull(result);
        assertEquals("draft_123", result.getId());
        assertEquals("Hello", result.getBody());
    }
}

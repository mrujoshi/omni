package com.omni.omniagent.domain.port;

import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.model.ExternalAccount;
import com.omni.omniagent.domain.repository.ExternalAccountRepository;
import com.omni.omniagent.domain.service.EmailServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * TDD Test cases for EmailService implementation.
 */
class EmailServiceTest {

    private EmailService emailService;
    private MailProvider mailProvider;
    private ExternalAccountRepository externalAccountRepository;

    @BeforeEach
    void setUp() {
        mailProvider = Mockito.mock(MailProvider.class);
        externalAccountRepository = Mockito.mock(ExternalAccountRepository.class);
        emailService = new EmailServiceImpl(
                Collections.singletonList(mailProvider),
                externalAccountRepository);

        // Set up a mock authenticated user in the SecurityContext
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("sub", "12345");
        attributes.put("email", "test@example.com");
        OAuth2User oauth2User = new DefaultOAuth2User(
                Collections.emptyList(), attributes, "sub");
        TestingAuthenticationToken auth = new TestingAuthenticationToken(oauth2User, null);
        auth.setAuthenticated(true);
        SecurityContextHolder.getContext().setAuthentication(auth);

        // Mock the ExternalAccount lookup
        ExternalAccount account = Mockito.mock(ExternalAccount.class);
        when(account.getEncryptedAccessToken()).thenReturn("real-access-token");
        when(externalAccountRepository.findByProviderIdAndUserEmail("google", "test@example.com"))
                .thenReturn(Optional.of(account));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldFetchInbox() {
        // Given
        EmailMessage msg = EmailMessage.builder()
                .id("1")
                .subject("Test Subject")
                .from("sender@example.com")
                .build();
        when(mailProvider.fetchInbox(anyString(), anyInt(), Mockito.nullable(Boolean.class))).thenReturn(List.of(msg));

        // When
        List<EmailMessage> result = emailService.fetchInbox(10, null);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Test Subject", result.get(0).subject());
    }

    @Test
    void shouldFetchUnreadEmailsOnly() {
        // Given
        EmailMessage msg = EmailMessage.builder()
                .id("2")
                .subject("Unread Email")
                .isRead(false)
                .build();
        when(mailProvider.fetchInbox(anyString(), anyInt(), Mockito.eq(true))).thenReturn(List.of(msg));

        // When
        List<EmailMessage> result = emailService.fetchInbox(5, true);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Unread Email", result.get(0).subject());
    }

    @Test
    void shouldFetchReadEmailsOnly() {
        // Given
        EmailMessage msg = EmailMessage.builder()
                .id("3")
                .subject("Read Email")
                .isRead(true)
                .build();
        when(mailProvider.fetchInbox(anyString(), anyInt(), Mockito.eq(false))).thenReturn(List.of(msg));

        // When
        List<EmailMessage> result = emailService.fetchInbox(5, false);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Read Email", result.get(0).subject());
    }

    @Test
    void shouldSearchEmails() {
        // Given
        EmailMessage msg = EmailMessage.builder()
                .id("2")
                .subject("Search Result")
                .build();
        when(mailProvider.searchEmails(anyString(), any(com.omni.omniagent.domain.model.SearchCriteria.class))).thenReturn(List.of(msg));

        // When
        List<EmailMessage> result = emailService.searchEmails(com.omni.omniagent.domain.model.SearchCriteria.builder().body("query").build());

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Search Result", result.get(0).subject());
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
        assertEquals("draft_123", result.id());
        assertEquals("Hello", result.body());
    }

    @Test
    void shouldPreviewBulkDelete() {
        // Given
        com.omni.omniagent.domain.model.DeletionResult preview = 
            new com.omni.omniagent.domain.model.DeletionResult(5, "query", false, "batch-123");
        when(mailProvider.previewBulkDelete(anyString(), anyString())).thenReturn(preview);

        // When
        com.omni.omniagent.domain.model.DeletionResult result = emailService.previewBulkDelete("query");

        // Then
        assertNotNull(result);
        assertEquals(5, result.count());
        assertEquals("batch-123", result.batchId());
    }

    @Test
    void shouldExecuteBulkDelete() {
        // Given
        com.omni.omniagent.domain.model.DeletionResult execution = 
            new com.omni.omniagent.domain.model.DeletionResult(5, "Categorized Deletion", true, "batch-123");
        when(mailProvider.executeBulkDelete(anyString(), anyString())).thenReturn(execution);

        // When
        com.omni.omniagent.domain.model.DeletionResult result = emailService.executeBulkDelete("batch-123");

        // Then
        assertNotNull(result);
        assertTrue(result.confirmed());
        assertEquals(5, result.count());
    }
}

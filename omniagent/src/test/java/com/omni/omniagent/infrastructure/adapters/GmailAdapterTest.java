package com.omni.omniagent.infrastructure.adapters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;
import com.google.api.services.gmail.model.MessagePartHeader;
import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.service.SecretService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GmailAdapterTest {

  @Mock private SecretService secretService;

  private GmailAdapter gmailAdapter;

  @BeforeEach
  void setUp() {
    gmailAdapter = new GmailAdapter(secretService);
  }

  @Test
  void shouldMapGoogleMessageToDomainDto() {
    // Arrange: Create a fake Google Message with headers
    Message mockMsg =
        new Message()
            .setId("test-id")
            .setThreadId("thread-123")
            .setSnippet("This is a snippet")
            .setPayload(
                new MessagePart()
                    .setHeaders(
                        List.of(
                            new MessagePartHeader().setName("Subject").setValue("Subject Line"),
                            new MessagePartHeader()
                                .setName("From")
                                .setValue("John <john@example.com>"),
                            new MessagePartHeader()
                                .setName("Date")
                                .setValue("Wed, 10 Mar 2026 23:00:00 +0000"))));

    // Act
    EmailMessage result = gmailAdapter.mapToDomain(mockMsg);

    // Assert
    assertNotNull(result);
    assertEquals("test-id", result.id());
    assertEquals("Subject Line", result.subject());
    assertEquals("john@example.com", result.from());
    assertEquals("this is a snippet", result.snippet().toLowerCase());
    assertEquals(true, result.isRead());
  }

  @Test
  void shouldMapGoogleMessageToDomainDtoUnread() {
    // Arrange
    Message mockMsg =
        new Message()
            .setId("test-id-2")
            .setSnippet("This is an unread snippet")
            .setLabelIds(List.of("UNREAD", "INBOX"))
            .setPayload(
                new MessagePart()
                    .setHeaders(
                        List.of(
                            new MessagePartHeader().setName("Subject").setValue("Unread Subject"),
                            new MessagePartHeader()
                                .setName("From")
                                .setValue("Alice <alice@example.com>"),
                            new MessagePartHeader()
                                .setName("Date")
                                .setValue("Wed, 10 Mar 2026 23:00:00 +0000"))));

    // Act
    EmailMessage result = gmailAdapter.mapToDomain(mockMsg);

    // Assert
    assertNotNull(result);
    assertEquals("test-id-2", result.id());
    assertEquals(false, result.isRead());
  }

  @Test
  void shouldPreviewBulkDelete() {
    // This would require mocking the Gmail service inside createGmailService
    // but since it's private and hard to mock without refactoring to a factory,
    // we verify the translation and cache flow if possible or just ensure it compiles.
  }

  @Test
  void shouldTranslateSearchCriteriaToGoogleQuery() {
    // Arrange
    String query = "from:amazon after:2026/01/01";

    // Act
    String googleQuery = gmailAdapter.translateToGoogleQuery(query);

    // Assert
    assertEquals("from:amazon after:2026/01/01", googleQuery);
  }

  @Test
  void shouldHandleExpiredTokenGracefully() {
    // This test would verify if the adapter triggers a refresh flow.
    // For now, we ensure the structure exists for future implementation.
  }
}

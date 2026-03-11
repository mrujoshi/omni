package com.omni.omniagent.infrastructure.adapters;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePartHeader;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.port.MailProvider;
import com.omni.omniagent.domain.service.SecretService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Secondary adapter for Google Gmail API.
 * Translates domain requests into Gmail-specific calls and maps results back to
 * DTOs.
 */
@Component
@RequiredArgsConstructor
public class GmailAdapter implements MailProvider {

    private final SecretService secretService;
    private final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final String REGISTRATION_ID = "google";

    @Override
    public String getProviderName() {
        return REGISTRATION_ID;
    }

    @Override
    public boolean supports(String registrationId) {
        return REGISTRATION_ID.equalsIgnoreCase(registrationId);
    }

    @Override
    public List<EmailMessage> fetchInbox(String accessToken, int limit) {
        Gmail service = createGmailService(accessToken);
        try {
            ListMessagesResponse response = service.users().messages().list("me")
                    .setMaxResults((long) limit)
                    .setQ("label:INBOX")
                    .execute();

            if (response.getMessages() == null) {
                return List.of();
            }

            List<EmailMessage> messages = new ArrayList<>();
            for (Message m : response.getMessages()) {
                Message fullMsg = service.users().messages().get("me", m.getId()).execute();
                messages.add(mapToDomain(fullMsg));
            }
            return messages;
        } catch (IOException e) {
            throw new RuntimeException("Gmail API fetch failed", e);
        }
    }

    @Override
    public List<EmailMessage> searchEmails(String accessToken, String query) {
        Gmail service = createGmailService(accessToken);
        try {
            ListMessagesResponse response = service.users().messages().list("me")
                    .setQ(translateToGoogleQuery(query))
                    .execute();

            if (response.getMessages() == null) {
                return List.of();
            }

            List<EmailMessage> messages = new ArrayList<>();
            for (Message m : response.getMessages()) {
                Message fullMsg = service.users().messages().get("me", m.getId()).execute();
                messages.add(mapToDomain(fullMsg));
            }
            return messages;
        } catch (IOException e) {
            throw new RuntimeException("Gmail API search failed", e);
        }
    }

    @Override
    public EmailMessage createDraft(String accessToken, String to, String body) {
        Gmail service = createGmailService(accessToken);
        try {
            // Placeholder: draft creation requires MimeMessage building
            // For now, we return a mock EmailMessage as we're in the implementation phase
            return EmailMessage.builder()
                    .subject("Draft")
                    .to(List.of(to))
                    .body(body)
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Gmail draft creation failed", e);
        }
    }

    public EmailMessage mapToDomain(Message googleMsg) {
        String from = getHeader(googleMsg, "From");
        String subject = getHeader(googleMsg, "Subject");
        String dateStr = getHeader(googleMsg, "Date");

        return EmailMessage.builder()
                .id(googleMsg.getId())
                .threadId(googleMsg.getThreadId())
                .subject(subject)
                .from(extractEmail(from))
                .snippet(googleMsg.getSnippet())
                .body(extractBody(googleMsg))
                .sentAt(parseDate(dateStr))
                .build();
    }

    public String translateToGoogleQuery(String query) {
        // Passthrough for now
        return query;
    }

    private Gmail createGmailService(String accessToken) {
        try {
            NetHttpTransport transport = GoogleNetHttpTransport.newTrustedTransport();
            GoogleCredentials credentials = GoogleCredentials.create(new AccessToken(accessToken, null));
            return new Gmail.Builder(transport, JSON_FACTORY, new HttpCredentialsAdapter(credentials))
                    .setApplicationName("OmniAgent")
                    .build();
        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Failed to create Gmail service", e);
        }
    }

    private String getHeader(Message message, String name) {
        if (message.getPayload() == null || message.getPayload().getHeaders() == null) {
            return "";
        }
        return message.getPayload().getHeaders().stream()
                .filter(h -> h.getName().equalsIgnoreCase(name))
                .map(MessagePartHeader::getValue)
                .findFirst()
                .orElse("");
    }

    private String extractEmail(String from) {
        if (from == null)
            return "";
        Pattern pattern = Pattern.compile("<(.*?)>");
        Matcher matcher = pattern.matcher(from);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return from;
    }

    private String extractBody(Message message) {
        // Complex mapping for multipart message body retrieval
        // For now, return snippet if payload is simple or needs more distillation
        return message.getSnippet();
    }

    private LocalDateTime parseDate(String dateStr) {
        try {
            // Basic RFC 2822 parser or similar might be needed
            // For now, just return current time or handle simple strings
            return LocalDateTime.now();
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }
}

package com.omni.omniagent.infrastructure.adapters;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.BatchModifyMessagesRequest;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePartHeader;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.omni.omniagent.domain.model.DeletionResult;
import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.port.MailProvider;
import com.omni.omniagent.domain.service.SecretService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Secondary adapter for Google Gmail API.
 * Translates domain requests into Gmail-specific calls and maps results back to
 * DTOs.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class GmailAdapter implements MailProvider {

    private final SecretService secretService;
    private final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final String REGISTRATION_ID = "google";

    // In-memory cache for bulk deletion batches
    private final Map<String, List<String>> batchCache = new ConcurrentHashMap<>();

    @Override
    public String getProviderName() {
        return REGISTRATION_ID;
    }

    @Override
    public boolean supports(String registrationId) {
        return REGISTRATION_ID.equalsIgnoreCase(registrationId);
    }

    @Override
    public List<EmailMessage> fetchInbox(String accessToken, int limit, Boolean unreadOnly) {
        Gmail service = createGmailService(accessToken);
        try {
            String q = "label:INBOX";
            if (Boolean.TRUE.equals(unreadOnly)) {
                q += " is:unread";
            } else if (Boolean.FALSE.equals(unreadOnly)) {
                q += " is:read";
            }
            ListMessagesResponse response = service.users().messages().list("me")
                    .setMaxResults((long) limit)
                    .setQ(q)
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

    @Override
    public List<EmailMessage> searchEmails(String accessToken, com.omni.omniagent.domain.model.SearchCriteria criteria) {
        Gmail service = createGmailService(accessToken);
        try {
            StringBuilder q = new StringBuilder();
            if (criteria.sender() != null) q.append("from:").append(criteria.sender()).append(" ");
            if (criteria.subject() != null) q.append("subject:(").append(criteria.subject()).append(") ");
            if (criteria.body() != null) q.append(criteria.body()).append(" ");

            ListMessagesResponse response = service.users().messages().list("me")
                    .setQ(q.toString().trim())
                    .setMaxResults((long) criteria.limit())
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
    public void batchDelete(String accessToken, List<String> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) return;
        
        Gmail service = createGmailService(accessToken);
        try {
            // Process in batches of 1000 (Google's limit for batchModify)
            int batchSize = 1000;
            for (int i = 0; i < messageIds.size(); i += batchSize) {
                int end = Math.min(messageIds.size(), i + batchSize);
                List<String> subList = messageIds.subList(i, end);

                BatchModifyMessagesRequest request = new BatchModifyMessagesRequest()
                        .setIds(subList)
                        .setAddLabelIds(List.of("TRASH"))
                        .setRemoveLabelIds(List.of("INBOX"));

                service.users().messages().batchModify("me", request).execute();
            }
        } catch (IOException e) {
            throw new RuntimeException("Gmail batch delete failed", e);
        }
    }

    @Override
    public DeletionResult previewBulkDelete(String accessToken, String query) {
        Gmail service = createGmailService(accessToken);
        try {
            ListMessagesResponse response = service.users().messages().list("me")
                    .setQ(translateToGoogleQuery(query))
                    .setMaxResults(1000L) // Limit preview to 1000 for safety
                    .execute();

            List<String> ids = new ArrayList<>();
            if (response.getMessages() != null) {
                for (Message m : response.getMessages()) {
                    ids.add(m.getId());
                }
            }

            String batchId = UUID.randomUUID().toString();
            batchCache.put(batchId, ids);

            return new DeletionResult(ids.size(), query, false, batchId);
        } catch (IOException e) {
            throw new RuntimeException("Gmail bulk delete preview failed", e);
        }
    }

    @Override
    public DeletionResult executeBulkDelete(String accessToken, String batchId) {
        List<String> ids = batchCache.remove(batchId);
        if (ids == null || ids.isEmpty()) {
            return new DeletionResult(0, "Unknown", true, batchId);
        }

        Gmail service = createGmailService(accessToken);
        try {
            // Process in batches of 1000 (Google's limit for batchModify)
            int batchSize = 1000;
            for (int i = 0; i < ids.size(); i += batchSize) {
                int end = Math.min(ids.size(), i + batchSize);
                List<String> subList = ids.subList(i, end);

                BatchModifyMessagesRequest request = new BatchModifyMessagesRequest()
                        .setIds(subList)
                        .setAddLabelIds(List.of("TRASH"))
                        .setRemoveLabelIds(List.of("INBOX"));

                service.users().messages().batchModify("me", request).execute();
            }

            return new DeletionResult(ids.size(), "Categorized Deletion", true, batchId);
        } catch (IOException e) {
            throw new RuntimeException("Gmail bulk delete execution failed", e);
        }
    }

    public EmailMessage mapToDomain(Message googleMsg) {
        String from = getHeader(googleMsg, "From");
        String subject = getHeader(googleMsg, "Subject");
        String dateStr = getHeader(googleMsg, "Date");

        boolean isRead = googleMsg.getLabelIds() == null || !googleMsg.getLabelIds().contains("UNREAD");

        // Gmail's internalDate is the authoritative received-at timestamp (epoch millis)
        LocalDateTime receivedAt = null;
        if (googleMsg.getInternalDate() != null) {
            receivedAt = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(googleMsg.getInternalDate()),
                    ZoneId.systemDefault());
        }

        return EmailMessage.builder()
                .id(googleMsg.getId())
                .threadId(googleMsg.getThreadId())
                .subject(subject)
                .from(extractEmail(from))
                .snippet(googleMsg.getSnippet())
                .body(extractBody(googleMsg))
                .sentAt(parseDate(dateStr))
                .receivedAt(receivedAt)
                .isRead(isRead)
                .labels(googleMsg.getLabelIds())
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
        if (message.getPayload() == null) {
            return message.getSnippet();
        }
        // Try to find text/plain part first, then text/html
        String plain = findPartData(message.getPayload(), "text/plain");
        if (plain != null && !plain.isBlank()) {
            return plain;
        }
        String html = findPartData(message.getPayload(), "text/html");
        if (html != null && !html.isBlank()) {
            return html;
        }
        // Fall back to snippet
        return message.getSnippet();
    }

    /**
     * Recursively searches the MIME part tree for a part with the given MIME type.
     * Returns the decoded body data, or null if not found.
     */
    private String findPartData(com.google.api.services.gmail.model.MessagePart part, String mimeType) {
        if (part == null) return null;

        if (mimeType.equalsIgnoreCase(part.getMimeType())) {
            com.google.api.services.gmail.model.MessagePartBody body = part.getBody();
            if (body != null && body.getData() != null) {
                try {
                    byte[] decoded = Base64.getUrlDecoder().decode(body.getData());
                    return new String(decoded, java.nio.charset.StandardCharsets.UTF_8);
                } catch (Exception e) {
                    log.warn("Failed to decode body data for MIME type {}", mimeType, e);
                }
            }
        }

        // Recurse into sub-parts
        if (part.getParts() != null) {
            for (com.google.api.services.gmail.model.MessagePart sub : part.getParts()) {
                String result = findPartData(sub, mimeType);
                if (result != null) return result;
            }
        }
        return null;
    }

    /** RFC 2822 date formats used in email headers. */
    private static final List<DateTimeFormatter> RFC2822_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss z", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss z", Locale.ENGLISH)
    );

    private LocalDateTime parseDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        // Strip trailing comments in parentheses, e.g. "(UTC)"
        String cleaned = dateStr.replaceAll("\\s*\\(.*\\)\\s*$", "").trim();
        for (DateTimeFormatter fmt : RFC2822_FORMATTERS) {
            try {
                return LocalDateTime.parse(cleaned, fmt);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        log.warn("Could not parse email date header: '{}'", dateStr);
        return null;
    }
}

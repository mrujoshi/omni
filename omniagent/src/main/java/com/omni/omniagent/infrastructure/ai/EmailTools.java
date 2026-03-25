package com.omni.omniagent.infrastructure.ai;

import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.port.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * AI-callable tools that expose email operations to the LLM.
 *
 * Returns Map&lt;String, String&gt; because Vertex AI's protobuf Struct parser
 * requires tool results to be JSON objects (maps), not plain strings.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailTools {

    private final EmailService emailService;

    @Tool(description = "Fetch the latest emails from the user's inbox. Returns a summary of emails with subject, from, and snippet. Use this to count emails or show inbox contents.")
    public Map<String, String> fetchInbox(
            @ToolParam(description = "Maximum number of emails to fetch, defaults to 50", required = false) Object limit,
            @ToolParam(description = "If true, fetches only unread emails. If false, fetches only read emails. If not provided, fetches both.", required = false) Boolean unreadOnly) {
        try {
            int effectiveLimit = parseLimit(limit);
            List<EmailMessage> emails = emailService.fetchInbox(effectiveLimit, unreadOnly);

            if (emails.isEmpty()) {
                return Map.of("count", "0", "result", "The inbox is empty. There are 0 emails.");
            }

            StringBuilder sb = new StringBuilder();
            sb.append("Found ").append(emails.size()).append(" emails in the inbox:\n\n");
            for (int i = 0; i < emails.size(); i++) {
                EmailMessage email = emails.get(i);
                sb.append(i + 1).append(". ");
                sb.append("Subject: ").append(email.subject() != null ? email.subject() : "(no subject)");
                sb.append(" | From: ").append(email.from() != null ? email.from() : "unknown");
                sb.append(" | Snippet: ").append(email.snippet() != null ? email.snippet() : "");
                sb.append(" | Status: ").append(email.isRead() ? "Read" : "Unread");
                sb.append("\n");
            }
            return Map.of("count", String.valueOf(emails.size()), "result", sb.toString());
        } catch (Exception e) {
            log.error("Failed to fetch inbox", e);
            return Map.of("error", "Failed to fetch inbox. The email service is currently unavailable.");
        }
    }

    @Tool(description = "Search for emails matching a query string. Supports queries like 'from:someone', 'subject:keyword', or free-text search.")
    public Map<String, String> searchEmails(
            @ToolParam(description = "The search query, e.g. 'from:boss', 'subject:urgent', or free text") String query) {
        try {
            List<EmailMessage> emails = emailService.searchEmails(query);

            if (emails.isEmpty()) {
                return Map.of("count", "0", "result", "No emails found matching query: " + query);
            }

            StringBuilder sb = new StringBuilder();
            sb.append("Found ").append(emails.size()).append(" emails matching '").append(query).append("':\n\n");
            for (int i = 0; i < emails.size(); i++) {
                EmailMessage email = emails.get(i);
                sb.append(i + 1).append(". ");
                sb.append("Subject: ").append(email.subject() != null ? email.subject() : "(no subject)");
                sb.append(" | From: ").append(email.from() != null ? email.from() : "unknown");
                sb.append(" | Snippet: ").append(email.snippet() != null ? email.snippet() : "");
                sb.append(" | Status: ").append(email.isRead() ? "Read" : "Unread");
                sb.append("\n");
            }
            return Map.of("count", String.valueOf(emails.size()), "result", sb.toString());
        } catch (Exception e) {
            log.error("Failed to search emails", e);
            return Map.of("error", "Failed to search emails. The email service is currently unavailable.");
        }
    }

    @Tool(description = "Stage 1: Calculate how many emails match a category for deletion. This is a PREVIEW. It does not delete anything. It returns a count and a batchId.")
    public Map<String, String> previewBulkDelete(
            @ToolParam(description = "The search query or category to delete, e.g. 'from:Lenskart'") String query) {
        try {
            com.omni.omniagent.domain.model.DeletionResult result = emailService.previewBulkDelete(query);
            return Map.of(
                    "count", String.valueOf(result.count()),
                    "batchId", result.batchId(),
                    "category", result.category(),
                    "message", "Found " + result.count() + " emails matching '" + query + "'. " +
                            "Would you like me to move them to the Trash? Please confirm (Yes/No).");
        } catch (Exception e) {
            log.error("Failed to preview bulk delete", e);
            return Map.of("error", "Failed to preview deletion. The email service is currently unavailable.");
        }
    }

    @Tool(description = "Stage 2: Actually execute the deletion (move to Trash) AFTER user confirmation. Requires a batchId from Stage 1.")
    public Map<String, String> executeBulkDelete(
            @ToolParam(description = "The batchId received from the preview step") String batchId) {
        try {
            com.omni.omniagent.domain.model.DeletionResult result = emailService.executeBulkDelete(batchId);
            return Map.of(
                    "count", String.valueOf(result.count()),
                    "result", "Successfully moved " + result.count() + " emails to the Trash.",
                    "confirmed", String.valueOf(result.confirmed()));
        } catch (Exception e) {
            log.error("Failed to execute bulk delete", e);
            return Map.of("error", "Failed to execute deletion. The email service encountered an error.");
        }
    }

    private int parseLimit(Object limit) {
        if (limit == null)
            return 50;
        try {
            double val;
            if (limit instanceof Number n) {
                val = n.doubleValue();
            } else {
                val = Double.parseDouble(limit.toString());
            }
            int result = (int) val;
            return result <= 0 ? 50 : result;
        } catch (Exception e) {
            log.warn("Invalid limit value: {}, using default 50", limit);
            return 50;
        }
    }
}

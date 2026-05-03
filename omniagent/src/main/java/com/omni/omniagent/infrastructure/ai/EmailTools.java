package com.omni.omniagent.infrastructure.ai;

import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.model.SearchCriteria;
import com.omni.omniagent.domain.port.EmailService;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * AI-callable tools that expose email operations to the LLM.
 *
 * <p>Returns Map&lt;String, String&gt; because Vertex AI's protobuf Struct parser requires tool
 * results to be JSON objects (maps), not plain strings.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailTools {

  private final EmailService emailService;

  private static final DateTimeFormatter DATE_FMT =
      DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

  // -----------------------------------------------------------------------
  // Date and Time
  // -----------------------------------------------------------------------

  @Tool(
      description =
          "Get the current date and time. Use this to understand relative times like 'today', 'yesterday', or 'last week'.")
  public Map<String, String> date() {
    return Map.of(
        "current_date", java.time.ZonedDateTime.now().format(DateTimeFormatter.RFC_1123_DATE_TIME));
  }

  // -----------------------------------------------------------------------
  // Fetch inbox
  // -----------------------------------------------------------------------

  @Tool(
      description =
          "Fetch the latest emails from the user's inbox. Returns emails with subject, sender, received date, snippet, and read status. Use this to count emails or show inbox contents.")
  public Map<String, String> fetchInbox(
      @ToolParam(
              description = "Maximum number of emails to fetch, defaults to 10",
              required = false)
          Object limit,
      @ToolParam(
              description =
                  "If true, fetches only unread emails. If false, fetches only read emails. If not provided, fetches both.",
              required = false)
          Boolean unreadOnly) {
    try {
      int effectiveLimit = parseLimit(limit);
      List<EmailMessage> emails = emailService.fetchInbox(effectiveLimit, unreadOnly);

      if (emails.isEmpty()) {
        return Map.of("count", "0", "result", "The inbox is empty. There are 0 emails.");
      }

      StringBuilder sb = new StringBuilder();
      sb.append("Found ").append(emails.size()).append(" email(s) in the inbox:\n");

      for (int i = 0; i < emails.size(); i++) {
        EmailMessage email = emails.get(i);
        sb.append("\n"); // blank line before each email
        sb.append(i + 1)
            .append(". **")
            .append(email.subject() != null ? email.subject() : "(no subject)")
            .append("**\n");
        sb.append("   From: ").append(email.from() != null ? email.from() : "unknown").append("\n");
        sb.append("   Date: ").append(formatDate(email)).append("\n");
        sb.append("   Snippet: ")
            .append(email.snippet() != null ? email.snippet() : "")
            .append("\n");
        sb.append("   Status: ").append(email.isRead() ? "Read" : "Unread");
      }

      return Map.of("count", String.valueOf(emails.size()), "result", sb.toString());
    } catch (Exception e) {
      log.error("Failed to fetch inbox", e);
      return Map.of("error", "Failed to fetch inbox. The email service is currently unavailable.");
    }
  }

  // -----------------------------------------------------------------------
  // Search emails
  // -----------------------------------------------------------------------

  @Tool(
      description =
          "Search for emails matching a query string. Supports queries like 'from:someone', 'subject:keyword', or free-text search.")
  public Map<String, String> searchEmails(
      @ToolParam(description = "The search query, e.g. 'from:boss', 'subject:urgent', or free text")
          String query) {
    try {
      List<EmailMessage> emails =
          emailService.searchEmails(SearchCriteria.builder().body(query).limit(50).build());

      if (emails.isEmpty()) {
        return Map.of("count", "0", "result", "No emails found matching query: " + query);
      }

      StringBuilder sb = new StringBuilder();
      sb.append("Found ")
          .append(emails.size())
          .append(" email(s) matching '")
          .append(query)
          .append("':\n");

      for (int i = 0; i < emails.size(); i++) {
        EmailMessage email = emails.get(i);
        sb.append("\n"); // blank line before each email
        sb.append(i + 1)
            .append(". **")
            .append(email.subject() != null ? email.subject() : "(no subject)")
            .append("**\n");
        sb.append("   From: ").append(email.from() != null ? email.from() : "unknown").append("\n");
        sb.append("   Date: ").append(formatDate(email)).append("\n");
        sb.append("   Snippet: ")
            .append(email.snippet() != null ? email.snippet() : "")
            .append("\n");
        sb.append("   Status: ").append(email.isRead() ? "Read" : "Unread");
      }

      return Map.of("count", String.valueOf(emails.size()), "result", sb.toString());
    } catch (Exception e) {
      log.error("Failed to search emails", e);
      return Map.of(
          "error", "Failed to search emails. The email service is currently unavailable.");
    }
  }

  // -----------------------------------------------------------------------
  // Fetch email bodies
  // -----------------------------------------------------------------------

  @Tool(
      description =
          """
            Retrieve the full body content of emails matching a subject keyword, sender, or date hint.
            Returns at most 3 email bodies to keep the response concise.
            Use this when the user wants to actually read the content of one or more specific emails.
            At least one of subject, sender, or dateHint must be provided.
            """)
  public Map<String, String> fetchEmailBodies(
      @ToolParam(description = "Subject keyword to search for (optional)", required = false)
          String subject,
      @ToolParam(
              description = "Sender email address or name to filter by (optional)",
              required = false)
          String sender,
      @ToolParam(
              description = "Date hint to help narrow the search, e.g. '28 March 2026' (optional)",
              required = false)
          String dateHint) {
    try {
      // Build a compound query string for the Gmail API
      StringBuilder queryBuilder = new StringBuilder();
      if (subject != null && !subject.isBlank()) {
        queryBuilder.append("subject:(").append(subject.trim()).append(") ");
      }
      if (sender != null && !sender.isBlank()) {
        queryBuilder.append("from:").append(sender.trim()).append(" ");
      }
      if (dateHint != null && !dateHint.isBlank()) {
        queryBuilder.append(dateHint.trim()).append(" ");
      }

      if (queryBuilder.isEmpty()) {
        return Map.of("error", "Please provide at least one of: subject, sender, or dateHint.");
      }

      List<EmailMessage> emails =
          emailService.searchEmails(
              SearchCriteria.builder()
                  .subject(subject)
                  .sender(sender)
                  .body(queryBuilder.toString().trim())
                  .limit(10) // fetch a few candidates then cap at 3
                  .build());

      if (emails.isEmpty()) {
        return Map.of("count", "0", "result", "No emails found matching the specified criteria.");
      }

      List<EmailMessage> limited = emails.stream().limit(3).toList();

      StringBuilder sb = new StringBuilder();
      sb.append("Showing body of ").append(limited.size()).append(" email(s) (capped at 3):\n");

      for (int i = 0; i < limited.size(); i++) {
        EmailMessage email = limited.get(i);
        sb.append("\n");
        sb.append("── Email ").append(i + 1).append(" ──\n");
        sb.append("**Subject:** ")
            .append(email.subject() != null ? email.subject() : "(no subject)")
            .append("\n");
        sb.append("**From:** ")
            .append(email.from() != null ? email.from() : "unknown")
            .append("\n");
        sb.append("**Date:** ").append(formatDate(email)).append("\n");
        sb.append("**Body:**\n")
            .append(email.body() != null && !email.body().isBlank() ? email.body() : "(empty body)")
            .append("\n");
      }

      return Map.of("count", String.valueOf(limited.size()), "result", sb.toString());
    } catch (Exception e) {
      log.error("Failed to fetch email bodies", e);
      return Map.of(
          "error", "Failed to retrieve email bodies. The email service is currently unavailable.");
    }
  }

  // -----------------------------------------------------------------------
  // Bulk delete (unchanged)
  // -----------------------------------------------------------------------

  @Tool(
      description =
          "Stage 1: Calculate how many emails match a category for deletion. This is a PREVIEW. It does not delete anything. It returns a count and a batchId.")
  public Map<String, String> previewBulkDelete(
      @ToolParam(description = "The search query or category to delete, e.g. 'from:Lenskart'")
          String query) {
    try {
      com.omni.omniagent.domain.model.DeletionResult result = emailService.previewBulkDelete(query);
      return Map.of(
          "count", String.valueOf(result.count()),
          "batchId", result.batchId(),
          "category", result.category(),
          "message",
              "Found "
                  + result.count()
                  + " emails matching '"
                  + query
                  + "'. "
                  + "Would you like me to move them to the Trash? Please confirm (Yes/No).");
    } catch (Exception e) {
      log.error("Failed to preview bulk delete", e);
      return Map.of(
          "error", "Failed to preview deletion. The email service is currently unavailable.");
    }
  }

  @Tool(
      description =
          "Stage 2: Actually execute the deletion (move to Trash) AFTER user confirmation. Requires a batchId from Stage 1.")
  public Map<String, String> executeBulkDelete(
      @ToolParam(description = "The batchId received from the preview step") String batchId) {
    try {
      com.omni.omniagent.domain.model.DeletionResult result =
          emailService.executeBulkDelete(batchId);
      return Map.of(
          "count", String.valueOf(result.count()),
          "result", "Successfully moved " + result.count() + " emails to the Trash.",
          "confirmed", String.valueOf(result.confirmed()));
    } catch (Exception e) {
      log.error("Failed to execute bulk delete", e);
      return Map.of("error", "Failed to execute deletion. The email service encountered an error.");
    }
  }

  // -----------------------------------------------------------------------
  // Helpers
  // -----------------------------------------------------------------------

  private String formatDate(EmailMessage email) {
    if (email.receivedAt() != null) {
      return email.receivedAt().format(DATE_FMT);
    }
    if (email.sentAt() != null) {
      return email.sentAt().format(DATE_FMT);
    }
    return "Unknown date";
  }

  private int parseLimit(Object limit) {
    if (limit == null) return 10;
    try {
      double val;
      if (limit instanceof Number n) {
        val = n.doubleValue();
      } else {
        val = Double.parseDouble(limit.toString());
      }
      int result = (int) val;
      return result <= 0 ? 10 : result;
    } catch (Exception e) {
      log.warn("Invalid limit value: {}, using default 10", limit);
      return 10;
    }
  }
}

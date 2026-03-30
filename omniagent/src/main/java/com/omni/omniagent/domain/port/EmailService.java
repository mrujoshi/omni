package com.omni.omniagent.domain.port;

import com.omni.omniagent.domain.model.EmailMessage;

import java.util.List;

/**
 * Port interface for email operations.
 * Defines the contract for fetching, searching, and creating emails.
 * Implementations (Adapters) will handle provider-specific logic (Gmail,
 * Outlook, etc.).
 */
public interface EmailService {

    /**
     * Fetches the latest emails from the inbox.
     *
     * @param limit maximum number of emails to fetch
     * @param unreadOnly true for only unread, false for only read, null for both
     * @return a list of EmailMessage DTOs
     */
    List<EmailMessage> fetchInbox(int limit, Boolean unreadOnly);

    /**
     * Searches for emails matching the given query.
     *
     * @param query the search query (e.g. "from:boss", "subject:urgent")
     * @return a list of matching EmailMessage DTOs
     */
    /**
     * Searches for emails matching the given criteria.
     *
     * @param criteria the search criteria
     * @return a list of matching EmailMessage DTOs
     */
    java.util.List<com.omni.omniagent.domain.model.EmailMessage> searchEmails(com.omni.omniagent.domain.model.SearchCriteria criteria);

    /**
     * Creates a draft email.
     *
     * @param to   the recipient email address
     * @param body the draft content
     * @return the created EmailMessage (draft)
     */
    com.omni.omniagent.domain.model.EmailMessage createDraft(String to, String body);

    /**
     * Batch deletes (moves to trash) a list of messages.
     *
     * @param messageIds list of message IDs to delete
     */
    void batchDelete(java.util.List<String> messageIds);

    /**
     * Stage 1: Calculate how many emails match the category for deletion.
     * Generates a temporary batchId for confirmed execution.
     *
     * @param categoryQuery the search query or natural language description
     * @return DeletionResult with count and batchId
     */
    com.omni.omniagent.domain.model.DeletionResult previewBulkDelete(String categoryQuery);

    /**
     * Stage 2: Actually execute the deletion (move to trash) after user confirmation.
     *
     * @param batchId the ID generated during preview
     * @return final DeletionResult
     */
    com.omni.omniagent.domain.model.DeletionResult executeBulkDelete(String batchId);
}

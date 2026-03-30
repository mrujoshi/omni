package com.omni.omniagent.domain.port;

/**
 * Strategy interface for provider-agnostic mail operations.
 * Each mail provider (Gmail, Outlook, Zoho, IMAP, etc.) implements
 * this interface so the core AI logic remains provider-agnostic.
 *
 * Stub for future mail-integration tasks — implementations will be
 * added when mail read/compose features are built.
 */
public interface MailProvider {

    /**
     * @return the canonical provider name (e.g. "google", "microsoft")
     */
    String getProviderName();

    /**
     * Checks whether this strategy handles the given OAuth2 registration ID.
     *
     * @param registrationId the Spring Security OAuth2 client registration ID
     * @return true if this provider handles the registration
     */
    boolean supports(String registrationId);

    /**
     * Fetches emails from the inbox.
     */
    java.util.List<com.omni.omniagent.domain.model.EmailMessage> fetchInbox(String accessToken, int limit, Boolean unreadOnly);

    /**
     * Searches emails using structured criteria.
     */
    java.util.List<com.omni.omniagent.domain.model.EmailMessage> searchEmails(String accessToken, com.omni.omniagent.domain.model.SearchCriteria criteria);

    /**
     * Batch deletes (moves to trash) a list of messages.
     */
    void batchDelete(String accessToken, java.util.List<String> messageIds);

    /**
     * Creates a draft.
     */
    com.omni.omniagent.domain.model.EmailMessage createDraft(String accessToken, String to, String body);

    /**
     * Stage 1: Calculate how many emails match the query.
     */
    com.omni.omniagent.domain.model.DeletionResult previewBulkDelete(String accessToken, String query);

    /**
     * Stage 2: Execute bulk move to trash.
     */
    com.omni.omniagent.domain.model.DeletionResult executeBulkDelete(String accessToken, String batchId);
}

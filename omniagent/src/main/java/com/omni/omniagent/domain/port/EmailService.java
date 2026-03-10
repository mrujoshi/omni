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
     * @return a list of EmailMessage DTOs
     */
    List<EmailMessage> fetchInbox(int limit);

    /**
     * Searches for emails matching the given query.
     *
     * @param query the search query (e.g. "from:boss", "subject:urgent")
     * @return a list of matching EmailMessage DTOs
     */
    List<EmailMessage> searchEmails(String query);

    /**
     * Creates a draft email.
     *
     * @param to   the recipient email address
     * @param body the draft content
     * @return the created EmailMessage (draft)
     */
    EmailMessage createDraft(String to, String body);
}

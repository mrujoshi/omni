package com.omni.omniagent.domain.service;

import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.port.EmailService;
import com.omni.omniagent.domain.port.MailProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Domain service implementing the EmailService port.
 * Orchestrates mail operations by delegating to the appropriate MailProvider.
 */
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final List<MailProvider> providers;

    @Override
    public List<EmailMessage> fetchInbox(int limit) {
        // Simple implementation: use the first available provider.
        // In a real scenario, we would select the provider based on the user's active
        // account.
        MailProvider provider = getPrimaryProvider();
        return provider.fetchInbox("dummy-token", limit);
    }

    @Override
    public List<EmailMessage> searchEmails(String query) {
        MailProvider provider = getPrimaryProvider();
        return provider.searchEmails("dummy-token", query);
    }

    @Override
    public EmailMessage createDraft(String to, String body) {
        MailProvider provider = getPrimaryProvider();
        return provider.createDraft("dummy-token", to, body);
    }

    private MailProvider getPrimaryProvider() {
        if (providers.isEmpty()) {
            throw new IllegalStateException("No mail providers configured");
        }
        return providers.get(0);
    }
}

package com.omni.omniagent.domain.service;

import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.model.ExternalAccount;
import com.omni.omniagent.domain.port.EmailService;
import com.omni.omniagent.domain.port.MailProvider;
import com.omni.omniagent.domain.repository.ExternalAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Domain service implementing the EmailService port.
 * Resolves the authenticated user's OAuth2 access token from the database
 * and delegates mail operations to the appropriate MailProvider.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final List<MailProvider> providers;
    private final ExternalAccountRepository externalAccountRepository;

    @Override
    public List<EmailMessage> fetchInbox(int limit, Boolean unreadOnly) {
        MailProvider provider = getPrimaryProvider();
        String accessToken = getAccessTokenForCurrentUser();
        return provider.fetchInbox(accessToken, limit, unreadOnly);
    }

    @Override
    public List<EmailMessage> searchEmails(com.omni.omniagent.domain.model.SearchCriteria criteria) {
        MailProvider provider = getPrimaryProvider();
        String accessToken = getAccessTokenForCurrentUser();
        return provider.searchEmails(accessToken, criteria);
    }

    @Override
    public void batchDelete(List<String> messageIds) {
        MailProvider provider = getPrimaryProvider();
        String accessToken = getAccessTokenForCurrentUser();
        provider.batchDelete(accessToken, messageIds);
    }

    @Override
    public EmailMessage createDraft(String to, String body) {
        MailProvider provider = getPrimaryProvider();
        String accessToken = getAccessTokenForCurrentUser();
        return provider.createDraft(accessToken, to, body);
    }

    @Override
    public com.omni.omniagent.domain.model.DeletionResult previewBulkDelete(String categoryQuery) {
        MailProvider provider = getPrimaryProvider();
        String accessToken = getAccessTokenForCurrentUser();
        return provider.previewBulkDelete(accessToken, categoryQuery);
    }

    @Override
    public com.omni.omniagent.domain.model.DeletionResult executeBulkDelete(String batchId) {
        MailProvider provider = getPrimaryProvider();
        String accessToken = getAccessTokenForCurrentUser();
        return provider.executeBulkDelete(accessToken, batchId);
    }

    /**
     * Resolves the OAuth2 access token for the currently authenticated user.
     * Looks up their Google ExternalAccount in the database and returns
     * the decrypted access token (decryption handled by JPA converter).
     */
    private String getAccessTokenForCurrentUser() {
        String userEmail = getAuthenticatedUserEmail();
        log.debug("Resolving access token for user: {}", userEmail);

        ExternalAccount account = externalAccountRepository
                .findByProviderIdAndUserEmail("google", userEmail)
                .orElseThrow(() -> new IllegalStateException(
                        "No Google account linked for user: " + userEmail
                                + ". Please log in via OAuth2 first at /oauth2/authorization/google"));

        String token = account.getEncryptedAccessToken();
        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "No access token stored for user: " + userEmail
                            + ". Please re-authenticate via OAuth2.");
        }

        log.debug("Resolved access token for user: {}", userEmail);
        return token;
    }

    /**
     * Extracts the email of the currently authenticated user from the
     * Spring Security context.
     */
    private String getAuthenticatedUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user. Please log in first.");
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof OidcUser oidcUser) {
            String email = oidcUser.getEmail();
            if (email != null)
                return email;
        }

        if (principal instanceof OAuth2User oauth2User) {
            Object email = oauth2User.getAttribute("email");
            if (email != null)
                return email.toString();

            Object preferred = oauth2User.getAttribute("preferred_username");
            if (preferred != null)
                return preferred.toString();
        }

        throw new IllegalStateException(
                "Could not extract email from authenticated principal: " + principal.getClass().getSimpleName());
    }

    private MailProvider getPrimaryProvider() {
        if (providers.isEmpty()) {
            throw new IllegalStateException("No mail providers configured");
        }
        return providers.get(0);
    }
}
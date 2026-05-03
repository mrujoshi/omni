package com.omni.omniagent.infrastructure.oauth2;

import com.omni.omniagent.domain.model.ExternalAccount;
import com.omni.omniagent.domain.model.User;
import com.omni.omniagent.domain.port.TokenStoragePort;
import com.omni.omniagent.domain.repository.ExternalAccountRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Infrastructure adapter implementing {@link TokenStoragePort}. Creates or updates ExternalAccount
 * entities with encrypted OAuth tokens. Token encryption is handled transparently by {@link
 * com.omni.omniagent.infrastructure.persistence.TokenEncryptionConverter}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TokenStorageAdapter implements TokenStoragePort {

  private final ExternalAccountRepository externalAccountRepository;
  private final com.omni.omniagent.domain.repository.MailProviderRepository mailProviderRepository;

  @Override
  @Transactional
  public void storeTokens(
      User user,
      String provider,
      String providerEmail,
      String accessToken,
      String refreshToken,
      LocalDateTime expiresAt) {

    ExternalAccount account =
        externalAccountRepository
            .findByProviderIdAndProviderEmail(provider, providerEmail)
            .orElseGet(
                () -> {
                  log.info(
                      "Creating new external account: provider={}, email={}",
                      provider,
                      providerEmail);
                  com.omni.omniagent.domain.model.MailProvider mailProvider =
                      mailProviderRepository
                          .findById(provider)
                          .orElseThrow(
                              () ->
                                  new IllegalArgumentException("Provider not found: " + provider));
                  ExternalAccount newAccount = new ExternalAccount();
                  newAccount.setProvider(mailProvider);
                  newAccount.setProviderEmail(providerEmail);
                  user.addExternalAccount(newAccount);
                  return newAccount;
                });

    // Update tokens (encryption is handled by JPA converter)
    account.setEncryptedAccessToken(accessToken);
    if (refreshToken != null) {
      account.setEncryptedRefreshToken(refreshToken);
    }
    account.setTokenExpiresAt(expiresAt);

    externalAccountRepository.save(account);
    log.info("Stored OAuth tokens for provider={}, email={}", provider, providerEmail);
  }
}

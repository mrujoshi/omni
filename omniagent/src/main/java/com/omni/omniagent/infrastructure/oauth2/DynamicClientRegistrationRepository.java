package com.omni.omniagent.infrastructure.oauth2;

import com.omni.omniagent.domain.model.MailProvider;
import com.omni.omniagent.domain.repository.MailProviderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.oidc.IdTokenClaimNames;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Custom ClientRegistrationRepository that fetches provider details
 * from the database at runtime. This allows for dynamic support
 * of any OAuth2/OIDC mail provider.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DynamicClientRegistrationRepository implements ClientRegistrationRepository, Iterable<ClientRegistration> {

    private final MailProviderRepository providerRepository;

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        log.debug("Fetching OAuth2 registration for provider: {}", registrationId);

        MailProvider provider = providerRepository.findById(registrationId)
                .orElseThrow(() -> {
                    log.error("Provider configuration not found in database for ID: {}", registrationId);
                    return new IllegalArgumentException("Provider not found: " + registrationId);
                });

        if (!"OAUTH2".equalsIgnoreCase(provider.getAuthType())) {
            log.error("Provider {} is not configured for OAuth2, auth_type is {}", registrationId,
                    provider.getAuthType());
            throw new IllegalArgumentException("Provider is not an OAuth2 provider: " + registrationId);
        }

        return toClientRegistration(provider);
    }

    @Override
    public java.util.Iterator<ClientRegistration> iterator() {
        log.debug("Discovering all available OAuth2 client registrations");
        return providerRepository.findAll().stream()
                .filter(p -> "OAUTH2".equalsIgnoreCase(p.getAuthType()))
                .map(this::toClientRegistration)
                .iterator();
    }

    private ClientRegistration toClientRegistration(MailProvider provider) {
        Set<String> scopes = Set.of();
        if (provider.getScopes() != null && !provider.getScopes().isEmpty()) {
            scopes = Arrays.stream(provider.getScopes().split("[,\\s]+"))
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet());
        }

        return ClientRegistration.withRegistrationId(provider.getId())
                .clientId(provider.getClientId())
                .clientSecret(provider.getClientSecret())
                .authorizationUri(provider.getAuthorizationUri())
                .tokenUri(provider.getTokenUri())
                .userInfoUri(provider.getUserInfoUri())
                .jwkSetUri(provider.getJwkSetUri())
                .scope(scopes)
                .userNameAttributeName(IdTokenClaimNames.SUB)
                .clientName(provider.getId().substring(0, 1).toUpperCase() + provider.getId().substring(1))
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .build();
    }
}

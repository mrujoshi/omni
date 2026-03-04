package com.omni.omniagent.domain.repository;

import com.omni.omniagent.domain.model.ExternalAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExternalAccountRepository extends JpaRepository<ExternalAccount, Long> {

    List<ExternalAccount> findByUserId(UUID userId);

    Optional<ExternalAccount> findByProviderEmail(String providerEmail);

    Optional<ExternalAccount> findByProviderAndProviderEmail(String provider, String providerEmail);
}

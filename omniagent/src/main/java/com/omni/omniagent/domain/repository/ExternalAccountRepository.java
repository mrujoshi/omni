package com.omni.omniagent.domain.repository;

import com.omni.omniagent.domain.model.ExternalAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ExternalAccountRepository extends JpaRepository<ExternalAccount, Long> {

  List<ExternalAccount> findByUserId(UUID userId);

  Optional<ExternalAccount> findByProviderEmail(String providerEmail);

  @Query(
      "SELECT e FROM ExternalAccount e WHERE e.provider.id = :providerId AND e.providerEmail = :providerEmail")
  Optional<ExternalAccount> findByProviderIdAndProviderEmail(
      String providerId, String providerEmail);

  @Query(
      "SELECT e FROM ExternalAccount e WHERE e.provider.id = :providerId AND e.user.email = :userEmail")
  Optional<ExternalAccount> findByProviderIdAndUserEmail(String providerId, String userEmail);
}

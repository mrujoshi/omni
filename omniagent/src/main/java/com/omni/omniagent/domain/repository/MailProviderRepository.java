package com.omni.omniagent.domain.repository;

import com.omni.omniagent.domain.model.MailProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MailProviderRepository extends JpaRepository<MailProvider, String> {
}

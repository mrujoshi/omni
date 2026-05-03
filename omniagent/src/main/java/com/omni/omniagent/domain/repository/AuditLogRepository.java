package com.omni.omniagent.domain.repository;

import com.omni.omniagent.domain.model.AuditLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

  List<AuditLog> findByUserIdOrderByCreatedAtDesc(UUID userId);
}

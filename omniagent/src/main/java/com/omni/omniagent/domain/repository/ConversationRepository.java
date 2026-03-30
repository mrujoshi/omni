package com.omni.omniagent.domain.repository;

import com.omni.omniagent.domain.model.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    List<Conversation> findByUserIdOrderByUpdatedAtDesc(UUID userId);

    /**
     * Fetch conversations updated within the given cutoff date, ordered newest-first.
     */
    List<Conversation> findByUserIdAndUpdatedAtAfterOrderByUpdatedAtDesc(UUID userId, LocalDateTime cutoff);

    /**
     * Count the number of USER-role messages in a conversation (for sidebar preview).
     */
    @Query("SELECT COUNT(m) FROM Message m WHERE m.conversation.id = :convId AND m.role = 'USER'")
    long countUserMessages(@Param("convId") UUID conversationId);
}

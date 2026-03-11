package com.omni.omniagent.domain.model;

import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Clean DTO representing an email message.
 * Decoupled from provider-specific JSON structures (Google, Outlook, etc.).
 */
@Builder
public record EmailMessage(
        String id,
        String threadId,
        String subject,
        String from,
        List<String> to,
        List<String> cc,
        List<String> bcc,
        String body,
        String snippet,
        LocalDateTime sentAt,
        LocalDateTime receivedAt,
        boolean isRead,
        List<String> labels) {
}

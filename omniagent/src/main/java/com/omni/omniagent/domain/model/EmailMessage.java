package com.omni.omniagent.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Clean DTO representing an email message.
 * Decoupled from provider-specific JSON structures (Google, Outlook, etc.).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailMessage {
    private String id;
    private String threadId;
    private String subject;
    private String from;
    private List<String> to;
    private List<String> cc;
    private List<String> bcc;
    private String body;
    private String snippet;
    private LocalDateTime sentAt;
    private LocalDateTime receivedAt;
    private boolean isRead;
    private List<String> labels;
}

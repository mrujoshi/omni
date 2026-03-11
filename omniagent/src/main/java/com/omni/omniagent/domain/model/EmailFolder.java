package com.omni.omniagent.domain.model;

import lombok.Builder;

/**
 * Clean DTO representing an email folder or label (e.g. INBOX, SENT, TRASH).
 * Decoupled from provider-specific structures.
 */
@Builder
public record EmailFolder(
        String id,
        String name,
        int unseenCount,
        int totalCount) {
}

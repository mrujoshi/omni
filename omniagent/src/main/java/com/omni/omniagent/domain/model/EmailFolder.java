package com.omni.omniagent.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Clean DTO representing an email folder or label (e.g. INBOX, SENT, TRASH).
 * Decoupled from provider-specific structures.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailFolder {
    private String id;
    private String name;
    private int unseenCount;
    private int totalCount;
}

package com.omni.omniagent.domain.model;

import lombok.Builder;

/**
 * Criteria for searching emails.
 */
@Builder
public record SearchCriteria(
    String subject,
    String body,
    String sender,
    int limit
) {}

package com.omni.omniagent.application.dto;

import java.util.List;

/**
 * Wrapper for a list of email categorization assignments.
 */
public record CategorizationResponse(
    List<EmailCategoryAssignment> assignments
) {}

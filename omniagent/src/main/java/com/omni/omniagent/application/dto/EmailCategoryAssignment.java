package com.omni.omniagent.application.dto;

/**
 * Represents a single email categorization assignment by the LLM.
 */
public record EmailCategoryAssignment(
    String messageId,
    String category // Promotions, Discounts, Order Updates, or Other
) {}

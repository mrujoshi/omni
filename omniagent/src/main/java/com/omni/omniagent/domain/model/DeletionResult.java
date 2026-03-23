package com.omni.omniagent.domain.model;

/**
 * Result of a bulk deletion operation.
 * 
 * @param count     the number of emails matching the category
 * @param category  the natural language or search query used
 * @param confirmed whether the deletion was actually executed
 * @param batchId   unique identifier for the calculated batch (used for Stage 2)
 */
public record DeletionResult(int count, String category, boolean confirmed, String batchId) {}

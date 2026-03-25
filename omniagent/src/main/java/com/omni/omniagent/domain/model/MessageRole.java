package com.omni.omniagent.domain.model;

/**
 * Represents the role of a message in a conversation.
 * Mirrors the standard LLM message format (OpenAI/Anthropic/Spring AI).
 */
public enum MessageRole {
    USER,
    ASSISTANT,
    TOOL,
    SYSTEM
}

package com.omni.omniagent.application.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Observes AI responses for refusal patterns.
 *
 * <p>If the LLM returns a non-fulfillment response (e.g. "I don't know",
 * "I am sorry"), this processor logs it as a structured event for
 * future fine-tuning analysis. The response is never mutated — this
 * is observation-only.</p>
 */
@Component
@Slf4j
public class AiResponseProcessor {

    /**
     * Refusal keywords that indicate the LLM could not fulfill the request.
     * Kept lowercase for case-insensitive matching.
     */
    private static final List<String> REFUSAL_KEYWORDS = List.of(
            "i am sorry",
            "i'm sorry",
            "i don't know",
            "i do not know",
            "i cannot",
            "i can't",
            "i'm unable",
            "i am unable",
            "as an ai",
            "i'm not able"
    );

    /**
     * Scans the AI response for refusal patterns and logs a structured
     * event if any are detected.
     *
     * @param response the raw LLM response text
     * @return the original response, unmodified
     */
    public String processResponse(String response) {
        if (response == null || response.isBlank()) {
            log.warn("AI_EMPTY_RESPONSE: LLM returned an empty response.");
            return response;
        }

        String lowerResponse = response.toLowerCase();
        for (String keyword : REFUSAL_KEYWORDS) {
            if (lowerResponse.contains(keyword)) {
                log.info("AI_REFUSAL_EVENT: LLM response contains refusal keyword '{}'. "
                        + "User query resulted in non-fulfillment. Check tool context. "
                        + "Response preview: {}",
                        keyword,
                        response.substring(0, Math.min(response.length(), 200)));
                return response;
            }
        }

        return response;
    }
}

package com.omni.omniagent.application;

import com.omni.omniagent.application.service.AiResponseProcessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD Test: Verifies that the AiResponseProcessor detects refusal
 * patterns in LLM responses and logs them as structured events.
 */
@ExtendWith(OutputCaptureExtension.class)
class AiResponseProcessorTest {

    private final AiResponseProcessor processor = new AiResponseProcessor();

    @Test
    @DisplayName("AI shrug test: 'I am sorry' triggers AI_REFUSAL_EVENT log")
    void shouldLogRefusalEventWhenLlmSaysIAmSorry(CapturedOutput output) {
        String refusalResponse = "I am sorry, but I cannot access your calendar at this time.";

        String result = processor.processResponse(refusalResponse);

        // Response should be returned unmodified
        assertEquals(refusalResponse, result);
        // Refusal event should be logged
        assertTrue(output.getOut().contains("AI_REFUSAL_EVENT"),
                "Expected AI_REFUSAL_EVENT in log output but got: " + output.getOut());
    }

    @Test
    @DisplayName("'I don't know' triggers refusal logging")
    void shouldLogRefusalEventForIDontKnow(CapturedOutput output) {
        String result = processor.processResponse("I don't know how to answer that question.");

        assertEquals("I don't know how to answer that question.", result);
        assertTrue(output.getOut().contains("AI_REFUSAL_EVENT"));
    }

    @Test
    @DisplayName("Normal response does NOT trigger refusal logging")
    void shouldNotLogRefusalForNormalResponse(CapturedOutput output) {
        String normalResponse = "Here are your latest 5 emails from today:";

        String result = processor.processResponse(normalResponse);

        assertEquals(normalResponse, result);
        assertFalse(output.getOut().contains("AI_REFUSAL_EVENT"));
    }

    @Test
    @DisplayName("Empty/null response triggers AI_EMPTY_RESPONSE log")
    void shouldLogEmptyResponseEvent(CapturedOutput output) {
        String result = processor.processResponse("");

        assertEquals("", result);
        assertTrue(output.getOut().contains("AI_EMPTY_RESPONSE"));
    }

    @Test
    @DisplayName("Null response is handled gracefully")
    void shouldHandleNullResponse(CapturedOutput output) {
        String result = processor.processResponse(null);

        assertNull(result);
        assertTrue(output.getOut().contains("AI_EMPTY_RESPONSE"));
    }
}

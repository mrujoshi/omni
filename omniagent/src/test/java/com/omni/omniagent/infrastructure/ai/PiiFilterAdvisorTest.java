package com.omni.omniagent.infrastructure.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.advisor.api.AdvisedRequest;
import org.springframework.ai.chat.client.advisor.api.AdvisedResponse;
import org.springframework.ai.chat.client.advisor.api.CallAroundAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PiiFilterAdvisorTest {

    private final PiiFilterAdvisor advisor = new PiiFilterAdvisor();

    @Test
    void shouldFilterEmailsAndPhoneNumbers() {
        // Arrange
        String rawContent = "Contact me at test@example.com or call 123-456-7890. SSN is 000-00-0000.";
        org.springframework.ai.chat.messages.AssistantMessage assistantMessage = new org.springframework.ai.chat.messages.AssistantMessage(
                rawContent);
        Generation generation = new Generation(assistantMessage);
        ChatResponse chatResponse = new ChatResponse(List.of(generation));

        AdvisedRequest request = mock(AdvisedRequest.class);
        AdvisedResponse response = mock(AdvisedResponse.class);
        CallAroundAdvisorChain chain = mock(CallAroundAdvisorChain.class);

        when(response.response()).thenReturn(chatResponse);
        when(chain.nextAroundCall(any())).thenReturn(response);

        // Act
        AdvisedResponse result = advisor.aroundCall(request, chain);

        // Assert
        String filteredContent = result.response().getResult().getOutput().getText();
        assertEquals("Contact me at [EMAIL_REDACTED] or call [PHONE_REDACTED]. SSN is [SSN_REDACTED].",
                filteredContent);
    }
}

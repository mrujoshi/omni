package com.omni.omniagent.infrastructure.ai;

import org.springframework.ai.chat.client.advisor.api.AdvisedRequest;
import org.springframework.ai.chat.client.advisor.api.AdvisedResponse;
import org.springframework.ai.chat.client.advisor.api.CallAroundAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAroundAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A global advisor (interceptor) that filters PII from LLM responses.
 * Scans for emails, phone numbers, and potential SSNs.
 */
@Component
public class PiiFilterAdvisor implements CallAroundAdvisor {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@([a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})");
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\b(\\d{3}[-.]?\\d{3}[-.]?\\d{4})\\b");
    private static final Pattern SSN_PATTERN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");

    @Override
    public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        AdvisedResponse advisedResponse = chain.nextAroundCall(advisedRequest);

        ChatResponse chatResponse = advisedResponse.response();
        List<Generation> filteredGenerations = chatResponse.getResults().stream()
                .map(generation -> {
                    org.springframework.ai.chat.messages.AssistantMessage assistantMessage = generation.getOutput();
                    String content = assistantMessage.getText();
                    String filteredContent = filterPii(content);

                    org.springframework.ai.chat.messages.AssistantMessage filteredMessage = new org.springframework.ai.chat.messages.AssistantMessage(
                            filteredContent,
                            assistantMessage.getMetadata(),
                            assistantMessage.getToolCalls());
                    return new Generation(filteredMessage, generation.getMetadata());
                })
                .collect(Collectors.toList());

        ChatResponse filteredChatResponse = new ChatResponse(filteredGenerations, chatResponse.getMetadata());
        return new AdvisedResponse(filteredChatResponse, advisedResponse.adviseContext());
    }

    private String filterPii(String content) {
        if (content == null)
            return null;
        String filtered = EMAIL_PATTERN.matcher(content).replaceAll("[EMAIL_REDACTED]");
        filtered = PHONE_PATTERN.matcher(filtered).replaceAll("[PHONE_REDACTED]");
        filtered = SSN_PATTERN.matcher(filtered).replaceAll("[SSN_REDACTED]");
        return filtered;
    }

    @Override
    public String getName() {
        return "PiiFilterAdvisor";
    }

    @Override
    public int getOrder() {
        return 0;
    }
}

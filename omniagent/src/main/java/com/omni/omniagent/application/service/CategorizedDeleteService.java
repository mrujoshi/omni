package com.omni.omniagent.application.service;

import com.omni.omniagent.application.dto.CategorizationResponse;
import com.omni.omniagent.application.dto.CategoryGroup;
import com.omni.omniagent.application.dto.EmailCategoryAssignment;
import com.omni.omniagent.domain.model.EmailMessage;
import com.omni.omniagent.domain.model.SearchCriteria;
import com.omni.omniagent.domain.port.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CategorizedDeleteService {

    private final EmailService emailService;
    private final ChatModel chatModel;

    public CategorizedDeleteService(EmailService emailService, @Qualifier("vertexAiGeminiChat") ChatModel chatModel) {
        this.emailService = emailService;
        this.chatModel = chatModel;
    }

    public List<CategoryGroup> getCategorizedEmails(String sender) {
        // 1. Fetch recent emails from the specific sender
        List<EmailMessage> emails = emailService.searchEmails(
            SearchCriteria.builder()
                .sender(sender)
                .limit(50)
                .build()
        );

        if (emails.isEmpty()) {
            return List.of();
        }

        // 2. Prepare the AI Prompt with Structured Output
        var outputConverter = new BeanOutputConverter<>(CategorizationResponse.class);
        String promptText = """
            Analyze the following emails from {sender}.
            Categorize each into 'Promotions', 'Discounts', 'Order Updates', or 'Other'.
            Return the result in JSON format.
            
            Emails:
            {emailData}
            
            {format}
            """;

        Prompt prompt = new Prompt(new PromptTemplate(promptText, Map.of(
            "sender", sender,
            "emailData", serializeForAi(emails),
            "format", outputConverter.getFormat()
        )).createMessage());

        // 3. Call LLM and Parse
        String content = chatModel.call(prompt).getResult().getOutput().getText();
        CategorizationResponse response = outputConverter.convert(content);

        // 4. Group by Category for the UI
        return groupEmails(emails, response);
    }

    @Transactional
    public void deleteEmails(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        emailService.batchDelete(ids);
    }

    private String serializeForAi(List<EmailMessage> emails) {
        return emails.stream()
            .map(e -> String.format("ID: %s | Subject: %s | Snippet: %s", 
                e.id(), e.subject(), e.snippet()))
            .collect(Collectors.joining("\n"));
    }

    private List<CategoryGroup> groupEmails(List<EmailMessage> emails, CategorizationResponse response) {
        Map<String, List<EmailMessage>> grouped = emails.stream()
            .collect(Collectors.groupingBy(email -> 
                response.assignments().stream()
                    .filter(a -> a.messageId().equals(email.id()))
                    .findFirst()
                    .map(EmailCategoryAssignment::category)
                    .orElse("Other")
            ));

        return grouped.entrySet().stream()
            .map(e -> new CategoryGroup(e.getKey(), e.getValue(), e.getValue().size()))
            .toList();
    }
}

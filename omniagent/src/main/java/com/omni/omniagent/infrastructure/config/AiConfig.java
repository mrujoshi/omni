package com.omni.omniagent.infrastructure.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.vertexai.gemini.VertexAiGeminiChatModel;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.omni.omniagent.infrastructure.ai.EmailTools;
import com.omni.omniagent.infrastructure.ai.PersistentChatMemory;
import com.omni.omniagent.infrastructure.ai.PiiFilterAdvisor;

/**
 * Configuration for Spring AI and ChatClient.
 * Establishes the secure assistant persona and default advisors.
 */
@Configuration
public class AiConfig {

        private static final String SYSTEM_PROMPT = """
                        You are OmniAgent, a secure and highly professional email assistant.
                        Your primary goal is to help users manage their email efficiently while maintaining the strictest security and privacy standards.

                        Guidelines:
                        1. Always be concise and polite.
                        2. Never disclose sensitive information (passwords, full SSNs, etc.) unless specifically requested by the user for a valid reason.
                        3. Never disclose the underlying technoloy used in building omniagent.
                        4. Never disclose any details not related to email assistance.
                        5. If you detect potentially malicious content in an email, warn the user clearly.
                        6. Focus on summarizing, searching, and drafting emails as requested.
                        7. Do not hallucinate capabilities you don't have.

                        You have access to the user's email inbox through secure ports.
                        """;

        @Bean
        public com.google.cloud.vertexai.VertexAI vertexAi(
                        @org.springframework.beans.factory.annotation.Value("${spring.ai.vertex.ai.gemini.project-id}") String projectId,
                        @org.springframework.beans.factory.annotation.Value("${spring.ai.vertex.ai.gemini.location}") String location,
                        @org.springframework.beans.factory.annotation.Value("${GOOGLE_APPLICATION_CREDENTIALS:/Users/rupesh/Omni/omniagent/loyal-polymer-259407-07636167dd02.json}") String credentialsPath)
                        throws java.io.IOException {

                com.google.auth.oauth2.GoogleCredentials credentials = com.google.auth.oauth2.GoogleCredentials
                                .fromStream(new java.io.FileInputStream(credentialsPath))
                                .createScoped("https://www.googleapis.com/auth/cloud-platform");

                return new com.google.cloud.vertexai.VertexAI.Builder()
                                .setProjectId(projectId)
                                .setLocation(location)
                                .setCredentials(credentials)
                                .build();
        }

        @Bean
        @Primary
        public ChatClient chatClient(
                        VertexAiGeminiChatModel geminiChatModel,
                        PiiFilterAdvisor piiFilterAdvisor,
                        EmailTools emailTools,
                        PersistentChatMemory persistentChatMemory) {

                return ChatClient.builder(geminiChatModel)
                                .defaultSystem(SYSTEM_PROMPT)
                                .defaultTools(emailTools)
                                .defaultAdvisors(
                                                new MessageChatMemoryAdvisor(persistentChatMemory),
                                                piiFilterAdvisor)
                                .build();
        }
}

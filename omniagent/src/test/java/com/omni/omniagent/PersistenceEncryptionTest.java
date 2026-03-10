package com.omni.omniagent;

import com.omni.omniagent.domain.model.*;
import com.omni.omniagent.domain.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TDD tests for the persistence and encryption layer.
 * Uses H2 in-memory database with the "test" profile.
 */
@DataJpaTest
@ActiveProfiles("test")
@ComponentScan(basePackages = {
                "com.omni.omniagent.domain.service",
                "com.omni.omniagent.infrastructure.security",
                "com.omni.omniagent.infrastructure.persistence"
})
class PersistenceEncryptionTest {

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private ExternalAccountRepository externalAccountRepository;

        @Autowired
        private ConversationRepository conversationRepository;

        @Autowired
        private MessageRepository messageRepository;

        @Autowired
        private AuditLogRepository auditLogRepository;

        @Autowired
        private MailProviderRepository mailProviderRepository;

        @Autowired
        private JdbcTemplate jdbcTemplate;

        // -----------------------------------------------------------------------
        // Test 1: The "Ciphertext" Test
        // Verify that the OAuth2 token is stored encrypted via ExternalAccount.
        // -----------------------------------------------------------------------
        @Test
        void shouldEncryptTokenAtRest() {
                // Arrange
                String plainRefreshToken = "secret-google-token-123";
                String plainAccessToken = "ya29.access-token-xyz";

                User user = new User();
                user.setEmail("cipher@test.com");
                userRepository.saveAndFlush(user);

                MailProvider googleProvider = new MailProvider();
                googleProvider.setId("GMAIL");
                googleProvider.setAuthType("OAUTH2");
                mailProviderRepository.saveAndFlush(googleProvider);

                ExternalAccount account = new ExternalAccount();
                account.setProvider(googleProvider);
                account.setProviderEmail("cipher@gmail.com");
                account.setEncryptedRefreshToken(plainRefreshToken);
                account.setEncryptedAccessToken(plainAccessToken);
                user.addExternalAccount(account);

                // Act
                userRepository.saveAndFlush(user);

                // Assert: raw DB values via JDBC (bypasses JPA converters)
                String rawRefreshToken = jdbcTemplate.queryForObject(
                                "SELECT encrypted_refresh_token FROM external_accounts WHERE provider_email = 'cipher@gmail.com'",
                                String.class);
                String rawAccessToken = jdbcTemplate.queryForObject(
                                "SELECT encrypted_access_token FROM external_accounts WHERE provider_email = 'cipher@gmail.com'",
                                String.class);

                assertNotNull(rawRefreshToken, "Encrypted refresh token should not be null");
                assertNotEquals(plainRefreshToken, rawRefreshToken,
                                "Raw DB value must NOT match the plain refresh token — it should be encrypted");
                assertNotEquals(plainAccessToken, rawAccessToken,
                                "Raw DB value must NOT match the plain access token — it should be encrypted");
                System.out.println("✅ Encrypted refresh_token in DB: " + rawRefreshToken);
                System.out.println("✅ Encrypted access_token in DB: " + rawAccessToken);
        }

        // -----------------------------------------------------------------------
        // Test 2: The "Round-Trip" Test
        // Verify transparent encrypt-on-write and decrypt-on-read.
        // -----------------------------------------------------------------------
        @Test
        void shouldDecryptTokenOnRead() {
                // Arrange
                String plainToken = "1//06xRt_secret_refresh_token";

                User user = new User();
                user.setEmail("roundtrip@test.com");
                userRepository.saveAndFlush(user);

                MailProvider outlookProvider = new MailProvider();
                outlookProvider.setId("OUTLOOK");
                outlookProvider.setAuthType("OAUTH2");
                mailProviderRepository.saveAndFlush(outlookProvider);

                ExternalAccount account = new ExternalAccount();
                account.setProvider(outlookProvider);
                account.setProviderEmail("roundtrip@outlook.com");
                account.setEncryptedRefreshToken(plainToken);
                user.addExternalAccount(account);
                userRepository.saveAndFlush(user);

                // Act: fetch via repository
                Optional<ExternalAccount> fetched = externalAccountRepository
                                .findByProviderEmail("roundtrip@outlook.com");

                // Assert
                assertTrue(fetched.isPresent(), "ExternalAccount should be found by provider email");
                assertEquals(plainToken, fetched.get().getEncryptedRefreshToken(),
                                "Decrypted token must match the original plain text");
        }

        // -----------------------------------------------------------------------
        // Test 3: Cascade Delete — User → ExternalAccounts
        // -----------------------------------------------------------------------
        @Test
        void shouldCascadeDeleteExternalAccounts() {
                // Arrange
                User user = new User();
                user.setEmail("cascade-accounts@test.com");

                MailProvider gProvider = new MailProvider();
                gProvider.setId("GMAIL");
                gProvider.setAuthType("OAUTH2");
                mailProviderRepository.saveAndFlush(gProvider);

                MailProvider oProvider = new MailProvider();
                oProvider.setId("OUTLOOK");
                oProvider.setAuthType("OAUTH2");
                mailProviderRepository.saveAndFlush(oProvider);

                ExternalAccount gmail = new ExternalAccount();
                gmail.setProvider(gProvider);
                gmail.setProviderEmail("cascade@gmail.com");
                gmail.setEncryptedRefreshToken("token-1");

                ExternalAccount outlook = new ExternalAccount();
                outlook.setProvider(oProvider);
                outlook.setProviderEmail("cascade@outlook.com");
                outlook.setEncryptedRefreshToken("token-2");

                user.addExternalAccount(gmail);
                user.addExternalAccount(outlook);
                userRepository.saveAndFlush(user);

                assertEquals(2, externalAccountRepository.count(),
                                "Two accounts should exist before deletion");

                // Act
                userRepository.delete(user);
                userRepository.flush();

                // Assert
                assertEquals(0, externalAccountRepository.count(),
                                "All external accounts should be deleted when user is deleted (cascade)");
        }

        // -----------------------------------------------------------------------
        // Test 4: Cascade Delete — Conversation → Messages
        // -----------------------------------------------------------------------
        @Test
        void shouldCascadeDeleteMessages() {
                // Arrange
                User user = new User();
                user.setEmail("cascade-messages@test.com");
                userRepository.saveAndFlush(user);

                Conversation conversation = new Conversation();
                conversation.setTitle("Help with project launch");
                user.addConversation(conversation);

                Message msg1 = new Message();
                msg1.setRole(MessageRole.USER);
                msg1.setContent("Help me draft an email.");
                conversation.addMessage(msg1);

                Message msg2 = new Message();
                msg2.setRole(MessageRole.ASSISTANT);
                msg2.setContent("Sure! What's the topic?");
                conversation.addMessage(msg2);

                Message msg3 = new Message();
                msg3.setRole(MessageRole.TOOL);
                msg3.setContent("{\"action\": \"draft_email\", \"status\": \"pending\"}");
                conversation.addMessage(msg3);

                userRepository.saveAndFlush(user);

                assertEquals(3, messageRepository.count(), "Three messages should exist");

                // Act: delete the user (cascades to conversations, then to messages)
                userRepository.delete(user);
                userRepository.flush();

                // Assert
                assertEquals(0, conversationRepository.count(), "Conversations should be cascade-deleted");
                assertEquals(0, messageRepository.count(), "All messages should be cascade-deleted");
        }

        // -----------------------------------------------------------------------
        // Test 5: AuditLog persistence
        // -----------------------------------------------------------------------
        @Test
        void shouldPersistAuditLog() {
                // Arrange
                User user = new User();
                user.setEmail("audit@test.com");
                userRepository.saveAndFlush(user);

                AuditLog log = new AuditLog();
                log.setUserId(user.getId());
                log.setActionType("TOKEN_REFRESH");
                log.setDetails("Refreshed Gmail OAuth token");
                log.setSuccess(true);

                // Act
                auditLogRepository.saveAndFlush(log);

                // Assert
                var logs = auditLogRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
                assertEquals(1, logs.size());
                assertEquals("TOKEN_REFRESH", logs.get(0).getActionType());
                assertNotNull(logs.get(0).getCreatedAt());
        }
}

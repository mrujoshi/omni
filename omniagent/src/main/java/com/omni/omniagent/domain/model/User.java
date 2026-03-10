package com.omni.omniagent.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Represents an authenticated OmniAgent user.
 * Credentials are stored in {@link ExternalAccount} (1:N relationship).
 * Conversations are stored in {@link Conversation} (1:N relationship).
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(name = "display_name")
    private String displayName;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExternalAccount> externalAccounts = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("updatedAt DESC")
    private List<Conversation> conversations = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Adds an external account with proper bidirectional linking.
     */
    public void addExternalAccount(ExternalAccount account) {
        externalAccounts.add(account);
        account.setUser(this);
    }

    /**
     * Removes an external account with proper bidirectional unlinking.
     */
    public void removeExternalAccount(ExternalAccount account) {
        externalAccounts.remove(account);
        account.setUser(null);
    }

    /**
     * Adds a conversation with proper bidirectional linking.
     */
    public void addConversation(Conversation conversation) {
        conversations.add(conversation);
        conversation.setUser(this);
    }

    /**
     * Removes a conversation with proper bidirectional unlinking.
     */
    public void removeConversation(Conversation conversation) {
        conversations.remove(conversation);
        conversation.setUser(null);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", email='" + email + '\'' +
                ", displayName='" + displayName + '\'' +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}

package com.omni.omniagent.domain.model;

import com.omni.omniagent.infrastructure.persistence.TokenEncryptionConverter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Represents an external email/service account linked to a User.
 * Supports 1:N relationship (one user can connect multiple providers).
 * OAuth tokens are encrypted at rest using AES-256-GCM.
 */
@Entity
@Table(name = "external_accounts", uniqueConstraints = @UniqueConstraint(columnNames = { "provider_id",
        "provider_email" }))
@Getter
@Setter
@NoArgsConstructor
public class ExternalAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private MailProvider provider;

    @Column(name = "provider_email", nullable = false)
    private String providerEmail;

    @Convert(converter = TokenEncryptionConverter.class)
    @Column(name = "encrypted_refresh_token", columnDefinition = "TEXT")
    private String encryptedRefreshToken;

    @Convert(converter = TokenEncryptionConverter.class)
    @Column(name = "encrypted_access_token", columnDefinition = "TEXT")
    private String encryptedAccessToken;

    @Column(name = "token_expires_at")
    private LocalDateTime tokenExpiresAt;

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

    @Override
    public String toString() {
        return "ExternalAccount{" +
                "id=" + id +
                ", provider=" + (provider != null ? provider.getId() : "null") +
                ", providerEmail='" + providerEmail + '\'' +
                ", encryptedRefreshToken='[PROTECTED]'" +
                ", encryptedAccessToken='[PROTECTED]'" +
                ", tokenExpiresAt=" + tokenExpiresAt +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}

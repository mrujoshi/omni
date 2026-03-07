package com.omni.omniagent.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Dynamic configuration for different mail providers.
 * Supports both OAuth2 and Basic authentication (IMAP/SMTP).
 */
@Entity
@Table(name = "mail_providers")
@Getter
@Setter
@NoArgsConstructor
public class MailProvider {

    @Id
    @Column(length = 50)
    private String id; // e.g., 'gmail', 'outlook', 'zoho', 'private_imap'

    @Column(name = "auth_type", length = 20)
    private String authType; // 'OAUTH2', 'BASIC'

    @Column(name = "authorization_uri", columnDefinition = "TEXT")
    private String authorizationUri;

    @Column(name = "token_uri", columnDefinition = "TEXT")
    private String tokenUri;

    @Column(name = "user_info_uri", columnDefinition = "TEXT")
    private String userInfoUri;

    @Column(name = "jwk_set_uri", columnDefinition = "TEXT")
    private String jwkSetUri;

    @Column(name = "client_id")
    private String clientId;

    @Column(name = "client_secret")
    private String clientSecret;

    @Column(columnDefinition = "TEXT")
    private String scopes; // Comma-separated or space-separated scopes

    @Column(name = "imap_host")
    private String imapHost;

    @Column(name = "imap_port")
    private Integer imapPort;

    @Column(name = "smtp_host")
    private String smtpHost;

    @Column(name = "smtp_port")
    private Integer smtpPort;
}

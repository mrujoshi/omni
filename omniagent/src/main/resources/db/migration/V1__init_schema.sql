-- ============================================================
-- OmniAgent Database Schema v1
-- PostgreSQL 16
-- ============================================================

-- 1. Identity Layer
CREATE TABLE IF NOT EXISTS users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255) NOT NULL UNIQUE,
    display_name    VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

-- 2. Credentials Layer (1:N with users)
CREATE TABLE IF NOT EXISTS external_accounts (
    id                          BIGSERIAL PRIMARY KEY,
    user_id                     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider                    VARCHAR(50) NOT NULL,       -- e.g. 'GMAIL', 'OUTLOOK'
    provider_email              VARCHAR(255) NOT NULL,
    encrypted_refresh_token     TEXT,                        -- AES-256-GCM encrypted
    encrypted_access_token      TEXT,                        -- AES-256-GCM encrypted
    token_expires_at            TIMESTAMP,
    created_at                  TIMESTAMP NOT NULL DEFAULT now(),
    updated_at                  TIMESTAMP NOT NULL DEFAULT now(),
    UNIQUE(provider, provider_email)
);

-- 3. Conversation & Context Layer
CREATE TABLE IF NOT EXISTS conversations (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           VARCHAR(500),
    summary         TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS messages (
    id                  BIGSERIAL PRIMARY KEY,
    conversation_id     UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    role                VARCHAR(20) NOT NULL,   -- 'USER', 'ASSISTANT', 'TOOL'
    content             TEXT NOT NULL,
    created_at          TIMESTAMP NOT NULL DEFAULT now()
);

-- 4. Audit & Safety Layer
CREATE TABLE IF NOT EXISTS audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    user_id         UUID,                       -- nullable for system-level actions
    action_type     VARCHAR(100) NOT NULL,
    details         TEXT,
    success         BOOLEAN NOT NULL DEFAULT true,
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

-- ============================================================
-- Performance Indexes
-- ============================================================

-- Fast token retrieval during AI tool calls
CREATE INDEX IF NOT EXISTS idx_external_accounts_user_id ON external_accounts(user_id);

-- Fast conversation listing per user
CREATE INDEX IF NOT EXISTS idx_conversations_user_id ON conversations(user_id);

-- Fast message loading for LLM context windows
CREATE INDEX IF NOT EXISTS idx_messages_conversation_id ON messages(conversation_id);

-- Audit log queries by user
CREATE INDEX IF NOT EXISTS idx_audit_logs_user_id ON audit_logs(user_id);

-- Partial index: accounts needing token refresh
CREATE INDEX IF NOT EXISTS idx_external_accounts_expired
    ON external_accounts(user_id, provider)
    WHERE token_expires_at < now();

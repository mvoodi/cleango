-- One-time links that connect a registration with a Telegram chat to confirm the phone number.

CREATE TABLE telegram_links
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users (id),
    token      VARCHAR(64) NOT NULL UNIQUE,
    chat_id    BIGINT,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_telegram_links_chat ON telegram_links (chat_id);

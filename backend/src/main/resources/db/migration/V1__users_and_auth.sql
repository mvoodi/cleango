-- Accounts, roles, saved addresses, one-time codes and uploaded files.

CREATE TABLE users
(
    id                       BIGSERIAL PRIMARY KEY,
    phone                    VARCHAR(20)  NOT NULL UNIQUE,
    email                    VARCHAR(255) NOT NULL UNIQUE,
    password_hash            VARCHAR(100) NOT NULL,
    full_name                VARCHAR(150) NOT NULL,
    status                   VARCHAR(30)  NOT NULL,
    phone_verified           BOOLEAN      NOT NULL DEFAULT FALSE,
    email_verified           BOOLEAN      NOT NULL DEFAULT FALSE,
    blocked_until            TIMESTAMPTZ,
    block_reason             TEXT,
    client_rating            NUMERIC(3, 2),
    client_rating_count      INTEGER      NOT NULL DEFAULT 0,
    personal_data_consent_at TIMESTAMPTZ  NOT NULL,
    created_at               TIMESTAMPTZ  NOT NULL,
    deleted_at               TIMESTAMPTZ
);

CREATE INDEX idx_users_status ON users (status);

CREATE TABLE user_roles
(
    user_id BIGINT      NOT NULL REFERENCES users (id),
    role    VARCHAR(30) NOT NULL,
    PRIMARY KEY (user_id, role)
);

CREATE TABLE addresses
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id),
    label      VARCHAR(50)  NOT NULL,
    district   VARCHAR(100) NOT NULL,
    street     VARCHAR(255) NOT NULL,
    apartment  VARCHAR(50),
    created_at TIMESTAMPTZ  NOT NULL,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX idx_addresses_user ON addresses (user_id);

CREATE TABLE otp_codes
(
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES users (id),
    purpose    VARCHAR(30) NOT NULL,
    code_hash  VARCHAR(100) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts   INTEGER     NOT NULL DEFAULT 0,
    used       BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_otp_codes_user_purpose ON otp_codes (user_id, purpose);

CREATE TABLE stored_files
(
    id            UUID PRIMARY KEY,
    owner_id      BIGINT       NOT NULL REFERENCES users (id),
    category      VARCHAR(30)  NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    content_type  VARCHAR(100) NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    storage_path  VARCHAR(500) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

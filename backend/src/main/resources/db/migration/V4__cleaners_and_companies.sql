-- Cleaning companies, cleaner profiles with identity documents and company invitations.

CREATE TABLE companies
(
    id                             BIGSERIAL PRIMARY KEY,
    owner_id                       BIGINT       NOT NULL UNIQUE REFERENCES users (id),
    legal_form                     VARCHAR(20)  NOT NULL,
    name                           VARCHAR(150) NOT NULL,
    inn                            VARCHAR(14)  NOT NULL,
    okpo                           VARCHAR(10)  NOT NULL,
    registration_number            VARCHAR(50)  NOT NULL,
    legal_address                  VARCHAR(255) NOT NULL,
    director_name                  VARCHAR(150) NOT NULL,
    contact_person                 VARCHAR(150) NOT NULL,
    contact_phone                  VARCHAR(20)  NOT NULL,
    service_area                   VARCHAR(255) NOT NULL,
    license_number                 VARCHAR(50)  NOT NULL,
    license_valid_until            DATE,
    bank_name                      VARCHAR(150) NOT NULL,
    bank_account                   VARCHAR(34)  NOT NULL,
    bank_bik                       VARCHAR(10)  NOT NULL,
    registration_certificate_file  UUID         NOT NULL REFERENCES stored_files (id),
    license_file                   UUID         NOT NULL REFERENCES stored_files (id),
    verification_status            VARCHAR(20)  NOT NULL,
    reject_reason                  TEXT,
    submitted_at                   TIMESTAMPTZ  NOT NULL,
    reviewed_at                    TIMESTAMPTZ,
    reviewed_by                    BIGINT REFERENCES users (id),
    blocked                        BOOLEAN      NOT NULL DEFAULT FALSE,
    block_reason                   TEXT,
    created_at                     TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_companies_verification ON companies (verification_status);

CREATE TABLE cleaner_profiles
(
    user_id             BIGINT PRIMARY KEY REFERENCES users (id),
    company_id          BIGINT REFERENCES companies (id),
    birth_date          DATE,
    photo_file          UUID REFERENCES stored_files (id),
    district            VARCHAR(100),
    experience_years    INTEGER      NOT NULL DEFAULT 0,
    schedule            VARCHAR(255),
    about               TEXT,
    personal_id_number  VARCHAR(14),
    id_card_front_file  UUID REFERENCES stored_files (id),
    id_card_back_file   UUID REFERENCES stored_files (id),
    selfie_file         UUID REFERENCES stored_files (id),
    verification_status VARCHAR(20)  NOT NULL,
    reject_reason       TEXT,
    submitted_at        TIMESTAMPTZ  NOT NULL,
    reviewed_at         TIMESTAMPTZ,
    reviewed_by         BIGINT REFERENCES users (id),
    online              BOOLEAN      NOT NULL DEFAULT FALSE,
    rating              NUMERIC(3, 2),
    rating_count        INTEGER      NOT NULL DEFAULT 0,
    completed_orders    INTEGER      NOT NULL DEFAULT 0,
    declined_orders     INTEGER      NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_cleaner_profiles_company ON cleaner_profiles (company_id);
CREATE INDEX idx_cleaner_profiles_verification ON cleaner_profiles (verification_status);

CREATE TABLE cleaner_service_types
(
    cleaner_id      BIGINT NOT NULL REFERENCES cleaner_profiles (user_id),
    service_type_id BIGINT NOT NULL REFERENCES service_types (id),
    PRIMARY KEY (cleaner_id, service_type_id)
);

CREATE TABLE company_invitations
(
    id           BIGSERIAL PRIMARY KEY,
    company_id   BIGINT      NOT NULL REFERENCES companies (id),
    user_id      BIGINT      NOT NULL REFERENCES users (id),
    status       VARCHAR(20) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    responded_at TIMESTAMPTZ
);

CREATE INDEX idx_company_invitations_user ON company_invitations (user_id, status);
CREATE UNIQUE INDEX uq_company_invitation_pending
    ON company_invitations (company_id, user_id) WHERE status = 'PENDING';

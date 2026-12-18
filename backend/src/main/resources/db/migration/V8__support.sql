-- Support tickets with a chat, internal notes and connected participants.

CREATE TABLE support_tickets
(
    id              BIGSERIAL PRIMARY KEY,
    author_id       BIGINT       NOT NULL REFERENCES users (id),
    order_id        BIGINT REFERENCES orders (id),
    subject         VARCHAR(200) NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    assignee_id     BIGINT REFERENCES users (id),
    escalated       BOOLEAN      NOT NULL DEFAULT FALSE,
    escalation_note TEXT,
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_support_tickets_status ON support_tickets (status, updated_at DESC);
CREATE INDEX idx_support_tickets_author ON support_tickets (author_id, updated_at DESC);

CREATE TABLE ticket_messages
(
    id         BIGSERIAL PRIMARY KEY,
    ticket_id  BIGINT      NOT NULL REFERENCES support_tickets (id),
    author_id  BIGINT REFERENCES users (id),
    text       TEXT        NOT NULL,
    internal   BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_ticket_messages_ticket ON ticket_messages (ticket_id, created_at);

CREATE TABLE ticket_participants
(
    ticket_id BIGINT NOT NULL REFERENCES support_tickets (id),
    user_id   BIGINT NOT NULL REFERENCES users (id),
    PRIMARY KEY (ticket_id, user_id)
);

-- Journal of actions of administrators and support operators (who, what, when).

CREATE TABLE audit_log
(
    id          BIGSERIAL PRIMARY KEY,
    actor_id    BIGINT       NOT NULL REFERENCES users (id),
    action      VARCHAR(60)  NOT NULL,
    target_type VARCHAR(40)  NOT NULL,
    target_id   BIGINT,
    details     TEXT,
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_audit_log_created ON audit_log (created_at DESC);
CREATE INDEX idx_audit_log_actor ON audit_log (actor_id);

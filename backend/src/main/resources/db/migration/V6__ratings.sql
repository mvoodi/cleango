-- Mutual ratings of client and cleaner after a completed order.

CREATE TABLE ratings
(
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT      NOT NULL REFERENCES orders (id),
    author_id  BIGINT      NOT NULL REFERENCES users (id),
    target_id  BIGINT      NOT NULL REFERENCES users (id),
    direction  VARCHAR(30) NOT NULL,
    score      INTEGER     NOT NULL CHECK (score BETWEEN 1 AND 5),
    comment    TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (order_id, author_id)
);

CREATE INDEX idx_ratings_target ON ratings (target_id, direction, created_at DESC);

-- Orders, their chosen options and the history of status changes.

CREATE SEQUENCE order_number_seq START WITH 10001;

CREATE TABLE orders
(
    id                BIGSERIAL PRIMARY KEY,
    number            VARCHAR(20)    NOT NULL UNIQUE,
    client_id         BIGINT         NOT NULL REFERENCES users (id),
    service_type_id   BIGINT         NOT NULL REFERENCES service_types (id),
    service_name      VARCHAR(100)   NOT NULL,
    area_sqm          INTEGER        NOT NULL CHECK (area_sqm > 0),
    district          VARCHAR(100)   NOT NULL,
    street            VARCHAR(255)   NOT NULL,
    apartment         VARCHAR(50),
    scheduled_at      TIMESTAMPTZ    NOT NULL,
    ends_at           TIMESTAMPTZ    NOT NULL,
    duration_minutes  INTEGER        NOT NULL,
    comment           TEXT,
    base_price        NUMERIC(10, 2) NOT NULL,
    extra_area_price  NUMERIC(10, 2) NOT NULL,
    options_price     NUMERIC(10, 2) NOT NULL,
    price             NUMERIC(10, 2) NOT NULL,
    status            VARCHAR(20)    NOT NULL,
    target_type       VARCHAR(20)    NOT NULL,
    target_cleaner_id BIGINT REFERENCES users (id),
    target_company_id BIGINT REFERENCES companies (id),
    cleaner_id        BIGINT REFERENCES users (id),
    company_id        BIGINT REFERENCES companies (id),
    cancel_reason     TEXT,
    cancelled_by      VARCHAR(20),
    accepted_at       TIMESTAMPTZ,
    completed_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ    NOT NULL,
    version           BIGINT         NOT NULL DEFAULT 0
);

CREATE INDEX idx_orders_client ON orders (client_id, created_at DESC);
CREATE INDEX idx_orders_cleaner ON orders (cleaner_id, scheduled_at);
CREATE INDEX idx_orders_feed ON orders (status, target_type, scheduled_at);
CREATE INDEX idx_orders_company ON orders (company_id, status);
CREATE INDEX idx_orders_target_company ON orders (target_company_id, status);

CREATE TABLE order_options
(
    order_id  BIGINT         NOT NULL REFERENCES orders (id),
    option_id BIGINT         NOT NULL REFERENCES service_options (id),
    name      VARCHAR(100)   NOT NULL,
    price     NUMERIC(10, 2) NOT NULL,
    PRIMARY KEY (order_id, option_id)
);

CREATE TABLE order_status_history
(
    id          BIGSERIAL PRIMARY KEY,
    order_id    BIGINT      NOT NULL REFERENCES orders (id),
    from_status VARCHAR(20),
    to_status   VARCHAR(20) NOT NULL,
    changed_by  BIGINT REFERENCES users (id),
    note        TEXT,
    changed_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_order_status_history_order ON order_status_history (order_id, changed_at);

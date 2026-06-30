CREATE TABLE IF NOT EXISTS customers (
    customer_id  UUID        PRIMARY KEY,
    full_name    TEXT        NOT NULL,
    email        TEXT        NOT NULL,
    country      TEXT        NOT NULL,
    created_at   TIMESTAMP   NOT NULL
);

CREATE TABLE IF NOT EXISTS orders (
    order_id      UUID           PRIMARY KEY,
    customer_id   UUID,
    order_amount  NUMERIC(12, 2) NOT NULL,
    currency      CHAR(3)        NOT NULL,
    status        TEXT,
    load_date     DATE           NOT NULL,
    updated_at    TIMESTAMP      NOT NULL
);

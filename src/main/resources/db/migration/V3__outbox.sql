CREATE TABLE event_outbox (
    event_id uuid PRIMARY KEY,
    purchase_id bigint NOT NULL REFERENCES purchases,
    customer_id bigint NOT NULL REFERENCES customers,
    product_id bigint NOT NULL REFERENCES digital_products,
    event_type varchar(32) NOT NULL CHECK (event_type IN ('ProductPurchased', 'AccessGranted')),
    created_at timestamptz NOT NULL,
    next_attempt_at timestamptz NOT NULL DEFAULT now(),
    published_at timestamptz,
    UNIQUE (purchase_id, event_type)
);
CREATE INDEX outbox_pending ON event_outbox (next_attempt_at) WHERE published_at IS NULL;

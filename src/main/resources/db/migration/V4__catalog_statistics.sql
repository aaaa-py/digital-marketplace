CREATE TABLE catalog_grants (
    purchase_id bigint PRIMARY KEY REFERENCES purchases,
    product_id bigint NOT NULL REFERENCES digital_products,
    event_id uuid NOT NULL UNIQUE REFERENCES event_outbox
);
CREATE INDEX catalog_grants_by_product ON catalog_grants (product_id);

CREATE VIEW catalog_statistics AS
SELECT product_id, count(*) AS grants
FROM catalog_grants
GROUP BY product_id;

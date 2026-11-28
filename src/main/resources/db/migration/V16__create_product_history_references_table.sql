CREATE TABLE product_history_references (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    history_type VARCHAR(50) NOT NULL,
    reference_id UUID NOT NULL,
    source_service VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    recorded_at TIMESTAMP NOT NULL,

    CONSTRAINT fk_product_history_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_product_history_product_id
    ON product_history_references(product_id);

CREATE INDEX idx_product_history_reference_id
    ON product_history_references(reference_id);

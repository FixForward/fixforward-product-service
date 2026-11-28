CREATE TABLE product_categories (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    parent_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,

    CONSTRAINT fk_product_category_parent
        FOREIGN KEY (parent_id)
        REFERENCES product_categories(id),

    CONSTRAINT chk_product_category_not_own_parent
        CHECK (parent_id IS NULL OR parent_id <> id)
);

CREATE INDEX idx_product_categories_parent_id
    ON product_categories(parent_id);

CREATE INDEX idx_product_categories_active
    ON product_categories(active);

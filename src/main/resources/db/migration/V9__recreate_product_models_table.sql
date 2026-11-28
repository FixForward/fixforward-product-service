CREATE TABLE product_models (
    id UUID PRIMARY KEY,

    brand_id UUID NOT NULL,

    name VARCHAR(150) NOT NULL,

    model_number VARCHAR(100),

    description VARCHAR(500),

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL,

    updated_at TIMESTAMP NOT NULL,

    CONSTRAINT fk_product_model_brand
        FOREIGN KEY (brand_id)
        REFERENCES brands(id),

    CONSTRAINT uq_product_model_brand_number
        UNIQUE (brand_id, model_number)
);

CREATE INDEX idx_product_models_brand_id
    ON product_models(brand_id);

CREATE INDEX idx_product_models_active
    ON product_models(active);

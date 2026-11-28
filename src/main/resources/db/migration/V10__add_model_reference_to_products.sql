ALTER TABLE products
ADD COLUMN model_id UUID;

ALTER TABLE products
ADD CONSTRAINT fk_products_model
FOREIGN KEY (model_id)
REFERENCES product_models(id);

CREATE INDEX idx_products_model_id
ON products(model_id);
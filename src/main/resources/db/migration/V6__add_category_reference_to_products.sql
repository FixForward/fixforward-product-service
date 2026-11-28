ALTER TABLE products
ADD COLUMN category_id UUID;

ALTER TABLE products
ADD CONSTRAINT fk_products_category
FOREIGN KEY (category_id)
REFERENCES product_categories(id);

CREATE INDEX idx_products_category_id
ON products(category_id);
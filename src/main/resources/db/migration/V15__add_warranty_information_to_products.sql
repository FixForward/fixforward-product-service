ALTER TABLE products
ADD COLUMN warranty_start_date DATE,
ADD COLUMN warranty_end_date DATE,
ADD COLUMN warranty_provider VARCHAR(150),
ADD COLUMN warranty_status VARCHAR(30);

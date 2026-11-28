ALTER TABLE products
ADD CONSTRAINT uq_products_serial_number
UNIQUE (serial_number);
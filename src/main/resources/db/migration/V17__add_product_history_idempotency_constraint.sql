ALTER TABLE product_history_references
    ADD CONSTRAINT uk_product_history_product_type_reference
    UNIQUE (product_id, history_type, reference_id);

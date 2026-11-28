package com.fixforward.product.repository;

import com.fixforward.product.entity.ProductModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductModelRepository
        extends JpaRepository<ProductModel, UUID> {
}

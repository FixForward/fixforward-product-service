
package com.fixforward.product.repository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fixforward.product.entity.Product;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    boolean existsBySerialNumber(String serialNumber);

    Optional<Product> findByIdAndCustomerId(UUID id, UUID customerId);

    List<Product> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    boolean existsBySerialNumberAndIdNot(String serialNumber, UUID id);

}

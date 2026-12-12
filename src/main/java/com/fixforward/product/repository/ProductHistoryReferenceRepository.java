package com.fixforward.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.fixforward.product.entity.ProductHistoryReference;

public interface ProductHistoryReferenceRepository extends JpaRepository<ProductHistoryReference, UUID> {
    List<ProductHistoryReference> findByProduct_Id(UUID productId);
    Optional<ProductHistoryReference> findByProduct_IdAndHistoryTypeAndReferenceId(
            UUID productId, String historyType, UUID referenceId);
}

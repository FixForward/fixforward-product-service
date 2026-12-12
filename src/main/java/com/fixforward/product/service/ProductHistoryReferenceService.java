package com.fixforward.product.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fixforward.product.entity.Product;
import com.fixforward.product.entity.ProductHistoryReference;
import com.fixforward.product.exception.ResourceNotFoundException;
import com.fixforward.product.repository.ProductHistoryReferenceRepository;
import com.fixforward.product.repository.ProductRepository;

@Service
public class ProductHistoryReferenceService {
    private final ProductHistoryReferenceRepository historyRepository;
    private final ProductRepository productRepository;

    public ProductHistoryReferenceService(ProductHistoryReferenceRepository historyRepository,
            ProductRepository productRepository) {
        this.historyRepository = historyRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductHistoryReference addHistoryReference(UUID productId, UUID customerId, String historyType,
            UUID referenceId, String sourceService, String description) {
        Product product = productRepository.findByIdAndCustomerId(productId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        ProductHistoryReference history = new ProductHistoryReference();
        history.setProduct(product);
        history.setHistoryType(historyType);
        history.setReferenceId(referenceId);
        history.setSourceService(sourceService);
        history.setDescription(description);
        history.setRecordedAt(LocalDateTime.now());
        return historyRepository.save(history);
    }

    /** Trusted service write: validates customer ownership and is idempotent per product/type/reference. */
    @Transactional
    public ProductHistoryReference addHistoryReferenceIdempotent(UUID productId, UUID customerId,
            String historyType, UUID referenceId, String sourceService, String description) {
        Product product = productRepository.findByIdAndCustomerId(productId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return historyRepository.findByProduct_IdAndHistoryTypeAndReferenceId(productId, historyType, referenceId)
                .orElseGet(() -> {
                    ProductHistoryReference history = new ProductHistoryReference();
                    history.setProduct(product);
                    history.setHistoryType(historyType);
                    history.setReferenceId(referenceId);
                    history.setSourceService(sourceService);
                    history.setDescription(description);
                    history.setRecordedAt(LocalDateTime.now());
                    return historyRepository.save(history);
                });
    }

    @Transactional(readOnly = true)
    public List<ProductHistoryReference> getHistoryReferences(UUID productId, UUID customerId) {
        productRepository.findByIdAndCustomerId(productId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return historyRepository.findByProduct_Id(productId);
    }
}

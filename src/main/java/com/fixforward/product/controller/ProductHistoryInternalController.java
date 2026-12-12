package com.fixforward.product.controller;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.fixforward.product.dto.ProductHistoryReferenceResponse;
import com.fixforward.product.entity.ProductHistoryReference;
import com.fixforward.product.service.ProductHistoryReferenceService;
import jakarta.validation.Valid;

/** Machine-to-machine write endpoint; customer ownership is checked against Product Service data. */
@RestController
@RequestMapping("/internal/v1/products")
public class ProductHistoryInternalController {
    private final ProductHistoryReferenceService historyService;
    public ProductHistoryInternalController(ProductHistoryReferenceService historyService) {
        this.historyService = historyService;
    }

    @PostMapping("/{productId}/history")
    public ResponseEntity<ProductHistoryReferenceResponse> addHistory(
            @PathVariable UUID productId, @Valid @RequestBody ProductHistoryInternalRequest request) {
        ProductHistoryReference history = historyService.addHistoryReferenceIdempotent(productId,
                request.customerId(), request.historyType(), request.referenceId(),
                request.sourceService(), request.description());
        ProductHistoryReferenceResponse response = new ProductHistoryReferenceResponse();
        response.setId(history.getId());
        response.setProductId(history.getProduct().getId());
        response.setHistoryType(history.getHistoryType());
        response.setReferenceId(history.getReferenceId());
        response.setSourceService(history.getSourceService());
        response.setDescription(history.getDescription());
        response.setRecordedAt(history.getRecordedAt());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    public record ProductHistoryInternalRequest(
            @jakarta.validation.constraints.NotNull UUID customerId,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=50) String historyType,
            @jakarta.validation.constraints.NotNull UUID referenceId,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=100) String sourceService,
            @jakarta.validation.constraints.Size(max=500) String description) { }
}

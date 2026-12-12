package com.fixforward.product.controller;

import java.util.UUID;

import com.fixforward.product.dto.ProductProviderSnapshotResponse;
import com.fixforward.product.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Internal Matching Service view for a product attached to an eligible repair request. */
@RestController
@RequestMapping("/internal/v1/products")
public class ProductProviderSnapshotController {
    private final ProductService productService;

    public ProductProviderSnapshotController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{productId}/provider-snapshot")
    public ProductProviderSnapshotResponse getProviderSnapshot(@PathVariable UUID productId) {
        return productService.getProviderSnapshot(productId);
    }
}

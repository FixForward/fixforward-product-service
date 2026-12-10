package com.fixforward.product.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fixforward.product.dto.ProductHistoryReferenceRequest;
import com.fixforward.product.dto.ProductHistoryReferenceResponse;
import com.fixforward.product.dto.ProductPassportResponse;
import com.fixforward.product.dto.ProductRegistrationRequest;
import com.fixforward.product.dto.ProductResponse;
import com.fixforward.product.dto.ProductUpdateRequest;
import com.fixforward.product.entity.ProductHistoryReference;
import com.fixforward.product.service.ProductHistoryReferenceService;
import com.fixforward.product.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ProductHistoryReferenceService historyService;

    public ProductController(
            ProductService productService,
            ProductHistoryReferenceService historyService) {

        this.productService = productService;
        this.historyService = historyService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> registerProduct(
            @Valid @RequestBody ProductRegistrationRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID customerId = getCustomerId(jwt);

        ProductResponse response =
                productService.registerProduct(request, customerId);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductUpdateRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID customerId = getCustomerId(jwt);

        ProductResponse response =
                productService.updateProduct(productId, request, customerId);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getCustomerProducts(
            @AuthenticationPrincipal Jwt jwt) {
        UUID customerId = getCustomerId(jwt);
        return ResponseEntity.ok(productService.getProductsForCustomer(customerId));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID customerId = getCustomerId(jwt);

        ProductResponse response =
                productService.getProductById(productId, customerId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{productId}/passport")
    public ResponseEntity<ProductPassportResponse> getProductPassport(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID customerId = getCustomerId(jwt);

        ProductPassportResponse response =
                productService.getProductPassport(productId, customerId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{productId}/history")
    public ResponseEntity<ProductHistoryReferenceResponse> addHistoryReference(
            @PathVariable UUID productId,
            @Valid @RequestBody ProductHistoryReferenceRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID customerId = getCustomerId(jwt);

        ProductHistoryReference history =
                historyService.addHistoryReference(
                        productId,
                        customerId,
                        request.getHistoryType(),
                        request.getReferenceId(),
                        request.getSourceService(),
                        request.getDescription());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapToHistoryResponse(history));
    }

    @GetMapping("/{productId}/history")
    public ResponseEntity<List<ProductHistoryReferenceResponse>> getHistoryReferences(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID customerId = getCustomerId(jwt);

        List<ProductHistoryReferenceResponse> response =
                historyService.getHistoryReferences(productId, customerId)
                        .stream()
                        .map(this::mapToHistoryResponse)
                        .toList();

        return ResponseEntity.ok(response);
    }

    private UUID getCustomerId(Jwt jwt) {

        String userIdClaim = jwt.getClaimAsString("userId");

        if (userIdClaim == null || userIdClaim.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT does not contain a valid userId claim");
        }

        return UUID.fromString(userIdClaim);
    }

    private ProductHistoryReferenceResponse mapToHistoryResponse(
            ProductHistoryReference history) {

        ProductHistoryReferenceResponse response =
                new ProductHistoryReferenceResponse();

        response.setId(history.getId());
        response.setProductId(history.getProduct().getId());
        response.setHistoryType(history.getHistoryType());
        response.setReferenceId(history.getReferenceId());
        response.setSourceService(history.getSourceService());
        response.setDescription(history.getDescription());
        response.setRecordedAt(history.getRecordedAt());

        return response;
    }
}

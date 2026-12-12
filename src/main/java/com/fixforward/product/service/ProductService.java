
package com.fixforward.product.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fixforward.product.dto.ProductHistoryReferenceResponse;
import com.fixforward.product.dto.ProductPassportResponse;
import com.fixforward.product.dto.ProductProviderSnapshotResponse;
import com.fixforward.product.dto.ProductRegistrationRequest;
import com.fixforward.product.dto.ProductResponse;
import com.fixforward.product.dto.ProductUpdateRequest;
import com.fixforward.product.entity.Product;
import com.fixforward.product.entity.ProductCategory;
import com.fixforward.product.entity.ProductHistoryReference;
import com.fixforward.product.entity.ProductModel;
import com.fixforward.product.exception.ResourceNotFoundException;
import com.fixforward.product.repository.ProductCategoryRepository;
import com.fixforward.product.repository.ProductModelRepository;
import com.fixforward.product.repository.ProductRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductModelRepository modelRepository;
    private final ProductHistoryReferenceService historyReferenceService;

    public ProductService(
            ProductRepository productRepository,
            ProductCategoryRepository categoryRepository,
            ProductModelRepository modelRepository,
            ProductHistoryReferenceService historyReferenceService) {

        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.modelRepository = modelRepository;
        this.historyReferenceService = historyReferenceService;
    }

    @Transactional
    public ProductResponse registerProduct(
            ProductRegistrationRequest request,
            UUID customerId) {

        validateWarrantyDates(
                request.getWarrantyStartDate(),
                request.getWarrantyEndDate());

        if (productRepository.existsBySerialNumber(
                request.getSerialNumber())) {
            throw new IllegalArgumentException(
                    "A product with this serial number is already registered");
        }

        ProductCategory category = null;

        if (request.getCategoryId() != null) {
            category = categoryRepository
                    .findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product category not found"));

            if (!category.isActive()) {
                throw new IllegalArgumentException(
                        "Product category is inactive");
            }
        }

        ProductModel model = null;

        if (request.getModelId() != null) {
            model = modelRepository
                    .findById(request.getModelId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product model not found"));

            if (!model.isActive()) {
                throw new IllegalArgumentException(
                        "Product model is inactive");
            }
        }

        Product product = new Product();

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setSerialNumber(request.getSerialNumber());
        product.setCustomerId(customerId);
        product.setCategory(category);
        product.setModel(model);

        product.setWarrantyStartDate(request.getWarrantyStartDate());
        product.setWarrantyEndDate(request.getWarrantyEndDate());
        product.setWarrantyProvider(request.getWarrantyProvider());
        product.setWarrantyStatus(request.getWarrantyStatus());

        Product savedProduct = productRepository.save(product);

        return mapToResponse(savedProduct);
    }

    @Transactional
    public ProductResponse updateProduct(
            UUID productId,
            ProductUpdateRequest request,
            UUID customerId) {

        validateWarrantyDates(
                request.getWarrantyStartDate(),
                request.getWarrantyEndDate());

        Product product = productRepository
                .findByIdAndCustomerId(productId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found"));

        if (productRepository.existsBySerialNumberAndIdNot(
                request.getSerialNumber(), productId)) {
            throw new IllegalArgumentException(
                    "Another product with this serial number already exists");
        }

        ProductCategory category = null;

        if (request.getCategoryId() != null) {
            category = categoryRepository
                    .findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product category not found"));

            if (!category.isActive()) {
                throw new IllegalArgumentException(
                        "Product category is inactive");
            }
        }

        ProductModel model = null;

        if (request.getModelId() != null) {
            model = modelRepository
                    .findById(request.getModelId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product model not found"));

            if (!model.isActive()) {
                throw new IllegalArgumentException(
                        "Product model is inactive");
            }
        }

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setSerialNumber(request.getSerialNumber());
        product.setCategory(category);
        product.setModel(model);

        product.setWarrantyStartDate(request.getWarrantyStartDate());
        product.setWarrantyEndDate(request.getWarrantyEndDate());
        product.setWarrantyProvider(request.getWarrantyProvider());
        product.setWarrantyStatus(request.getWarrantyStatus());

        Product updatedProduct = productRepository.save(product);

        return mapToResponse(updatedProduct);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsForCustomer(UUID customerId) {
        return productRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::mapToResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(
            UUID productId,
            UUID customerId) {

        Product product = productRepository
                .findByIdAndCustomerId(productId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found"));

        return mapToResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductPassportResponse getProductPassport(
            UUID productId,
            UUID customerId) {

        Product product = productRepository
                .findByIdAndCustomerId(productId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found"));

        List<ProductHistoryReferenceResponse> historyReferences =
                historyReferenceService
                        .getHistoryReferences(productId, customerId)
                        .stream()
                        .map(this::mapToHistoryResponse)
                        .toList();

        ProductPassportResponse passport = new ProductPassportResponse();

        passport.setProduct(mapToResponse(product));
        passport.setHistoryReferences(historyReferences);

        return passport;
    }

    @Transactional(readOnly = true)
    public ProductProviderSnapshotResponse getProviderSnapshot(UUID productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        ProductModel model = product.getModel();
        String brandName = model == null || model.getBrand() == null ? null : model.getBrand().getName();
        return new ProductProviderSnapshotResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getCategory() == null ? null : product.getCategory().getId(),
                product.getCategory() == null ? null : product.getCategory().getName(),
                model == null ? null : model.getId(),
                model == null ? null : model.getName(),
                model == null ? null : model.getModelNumber(),
                brandName,
                product.getWarrantyStartDate(),
                product.getWarrantyEndDate(),
                product.getWarrantyProvider(),
                product.getWarrantyStatus());
    }

    private void validateWarrantyDates(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate != null
                && endDate != null
                && endDate.isBefore(startDate)) {

            throw new IllegalArgumentException(
                    "Warranty end date cannot be before warranty start date");
        }
    }

    private ProductResponse mapToResponse(Product product) {

        ProductResponse response = new ProductResponse();

        response.setId(product.getId());
        response.setName(product.getName());
        response.setDescription(product.getDescription());
        response.setSerialNumber(product.getSerialNumber());

        if (product.getCategory() != null) {
            response.setCategoryId(product.getCategory().getId());
        }

        if (product.getModel() != null) {
            response.setModelId(product.getModel().getId());
        }

        response.setCreatedAt(product.getCreatedAt());
        response.setUpdatedAt(product.getUpdatedAt());

        response.setWarrantyStartDate(product.getWarrantyStartDate());
        response.setWarrantyEndDate(product.getWarrantyEndDate());
        response.setWarrantyProvider(product.getWarrantyProvider());
        response.setWarrantyStatus(product.getWarrantyStatus());

        return response;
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
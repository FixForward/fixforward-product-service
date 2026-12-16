
package com.fixforward.product.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fixforward.product.dto.ProductHistoryReferenceResponse;
import com.fixforward.product.dto.ProductPassportResponse;
import com.fixforward.product.dto.ProductRegistrationRequest;
import com.fixforward.product.dto.ProductResponse;
import com.fixforward.product.dto.ProductUpdateRequest;
import com.fixforward.product.entity.Product;
import com.fixforward.product.entity.ProductCategory;
import com.fixforward.product.entity.ProductHistoryReference;
import com.fixforward.product.exception.ResourceNotFoundException;
import com.fixforward.product.repository.ProductCategoryRepository;
import com.fixforward.product.repository.ProductModelRepository;
import com.fixforward.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductCategoryRepository categoryRepository;

    @Mock
    private ProductModelRepository modelRepository;

    @Mock
    private ProductHistoryReferenceService historyReferenceService;

    @InjectMocks
    private ProductService productService;

    private UUID customerId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
    }

    private ProductRegistrationRequest validRegistrationRequest() {
        ProductRegistrationRequest request =
                new ProductRegistrationRequest();

        request.setName("Samsung Refrigerator");
        request.setDescription("Double door refrigerator");
        request.setSerialNumber("FF-TEST-001");

        return request;
    }

    private ProductUpdateRequest validUpdateRequest() {
        ProductUpdateRequest request = new ProductUpdateRequest();

        request.setName("Updated Refrigerator");
        request.setDescription("Updated description");
        request.setSerialNumber("FF-TEST-001");

        return request;
    }

    @Test
    void registerProductSuccessfully() {

        ProductRegistrationRequest request =
                validRegistrationRequest();

        when(productRepository.existsBySerialNumber(
                request.getSerialNumber()))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response =
                productService.registerProduct(request, customerId);

        assertEquals("Samsung Refrigerator", response.getName());
        assertEquals("FF-TEST-001", response.getSerialNumber());

        verify(productRepository).save(any(Product.class));
    }

    @Test
    void registerProductWithDuplicateSerialNumberThrowsException() {

        ProductRegistrationRequest request =
                validRegistrationRequest();

        when(productRepository.existsBySerialNumber(
                request.getSerialNumber()))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> productService.registerProduct(request, customerId));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void registerProductWithInvalidWarrantyDatesThrowsException() {

        ProductRegistrationRequest request =
                validRegistrationRequest();

        request.setWarrantyStartDate(LocalDate.of(2026, 12, 31));
        request.setWarrantyEndDate(LocalDate.of(2026, 1, 1));

        assertThrows(
                IllegalArgumentException.class,
                () -> productService.registerProduct(request, customerId));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void registerProductWithInactiveCategoryThrowsException() {

        ProductRegistrationRequest request =
                validRegistrationRequest();

        UUID categoryId = UUID.randomUUID();
        request.setCategoryId(categoryId);

        ProductCategory category = new ProductCategory();
        category.setActive(false);

        when(productRepository.existsBySerialNumber(
                request.getSerialNumber()))
                .thenReturn(false);

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        assertThrows(
                IllegalArgumentException.class,
                () -> productService.registerProduct(request, customerId));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void registerProductWithMissingCategoryThrowsException() {

        ProductRegistrationRequest request =
                validRegistrationRequest();

        UUID categoryId = UUID.randomUUID();
        request.setCategoryId(categoryId);

        when(productRepository.existsBySerialNumber(
                request.getSerialNumber()))
                .thenReturn(false);

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.registerProduct(request, customerId));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void registerProductWithMissingModelThrowsException() {

        ProductRegistrationRequest request =
                validRegistrationRequest();

        UUID modelId = UUID.randomUUID();
        request.setModelId(modelId);

        when(productRepository.existsBySerialNumber(
                request.getSerialNumber()))
                .thenReturn(false);

        when(modelRepository.findById(modelId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.registerProduct(request, customerId));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getProductByIdSuccessfullyForOwner() {

        UUID productId = UUID.randomUUID();

        Product product = new Product();
        product.setName("Samsung Refrigerator");
        product.setSerialNumber("FF-TEST-001");
        product.setCustomerId(customerId);

        when(productRepository.findByIdAndCustomerId(
                productId, customerId))
                .thenReturn(Optional.of(product));

        ProductResponse response =
                productService.getProductById(productId, customerId);

        assertEquals("Samsung Refrigerator", response.getName());
        assertEquals("FF-TEST-001", response.getSerialNumber());
    }

    @Test
    void getProductByIdForAnotherCustomerThrowsException() {

        UUID productId = UUID.randomUUID();

        when(productRepository.findByIdAndCustomerId(
                productId, customerId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductById(productId, customerId));
    }

    @Test
    void updateProductSuccessfullyForOwner() {

        UUID productId = UUID.randomUUID();

        Product existingProduct = new Product();
        existingProduct.setName("Old Refrigerator");
        existingProduct.setSerialNumber("FF-TEST-001");
        existingProduct.setCustomerId(customerId);

        ProductUpdateRequest request = validUpdateRequest();

        when(productRepository.findByIdAndCustomerId(
                productId, customerId))
                .thenReturn(Optional.of(existingProduct));

        when(productRepository.existsBySerialNumberAndIdNot(
                request.getSerialNumber(), productId))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response =
                productService.updateProduct(
                        productId, request, customerId);

        assertEquals("Updated Refrigerator", response.getName());
        assertEquals("FF-TEST-001", response.getSerialNumber());

        verify(productRepository).save(any(Product.class));
    }

    @Test
    void updateProductForAnotherCustomerThrowsException() {

        UUID productId = UUID.randomUUID();

        when(productRepository.findByIdAndCustomerId(
                productId, customerId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.updateProduct(
                        productId,
                        validUpdateRequest(),
                        customerId));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateProductWithDuplicateSerialNumberThrowsException() {

        UUID productId = UUID.randomUUID();

        Product existingProduct = new Product();
        existingProduct.setName("Old Refrigerator");
        existingProduct.setSerialNumber("FF-TEST-001");
        existingProduct.setCustomerId(customerId);

        ProductUpdateRequest request = validUpdateRequest();

        when(productRepository.findByIdAndCustomerId(
                productId, customerId))
                .thenReturn(Optional.of(existingProduct));

        when(productRepository.existsBySerialNumberAndIdNot(
                request.getSerialNumber(), productId))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> productService.updateProduct(
                        productId, request, customerId));

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getProductPassportSuccessfully() {

        UUID productId = UUID.randomUUID();
        UUID referenceId = UUID.randomUUID();

        Product product = new Product();
        product.setName("Samsung Refrigerator");
        product.setSerialNumber("FF-TEST-001");
        product.setCustomerId(customerId);

        ProductHistoryReference history = new ProductHistoryReference();
        history.setProduct(product);
        history.setHistoryType("REPAIR");
        history.setReferenceId(referenceId);
        history.setSourceService("fixforward-repair-service");
        history.setDescription("Compressor repaired");
        history.setRecordedAt(LocalDateTime.now());

        when(productRepository.findByIdAndCustomerId(
                productId, customerId))
                .thenReturn(Optional.of(product));

        when(historyReferenceService.getHistoryReferences(
                productId, customerId))
                .thenReturn(List.of(history));

        ProductPassportResponse response =
                productService.getProductPassport(productId, customerId);

        assertNotNull(response.getProduct());
        assertEquals(
                "Samsung Refrigerator",
                response.getProduct().getName());

        assertEquals(1, response.getHistoryReferences().size());

        ProductHistoryReferenceResponse historyResponse =
                response.getHistoryReferences().get(0);

        assertEquals("REPAIR", historyResponse.getHistoryType());
        assertEquals(referenceId, historyResponse.getReferenceId());
        assertEquals(
                "fixforward-repair-service",
                historyResponse.getSourceService());

        verify(historyReferenceService)
                .getHistoryReferences(productId, customerId);
    }
    @Test
    void getProductPassportForAnotherCustomerThrowsBeforeLoadingHistory() {
        UUID productId = UUID.randomUUID();

        when(productRepository.findByIdAndCustomerId(productId, customerId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductPassport(productId, customerId));

        verify(historyReferenceService, never())
                .getHistoryReferences(any(UUID.class), any(UUID.class));
    }

    @Test
    void listsOnlyProductsReturnedForAuthenticatedCustomerInRepositoryOrder() {
        Product first = new Product();
        first.setName("Laptop");
        first.setSerialNumber("FF-LAPTOP-01");
        first.setCustomerId(customerId);
        Product second = new Product();
        second.setName("Refrigerator");
        second.setSerialNumber("FF-FRIDGE-02");
        second.setCustomerId(customerId);

        when(productRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId))
                .thenReturn(List.of(first, second));

        List<ProductResponse> response = productService.getProductsForCustomer(customerId);

        assertEquals(2, response.size());
        assertEquals("Laptop", response.get(0).getName());
        assertEquals("Refrigerator", response.get(1).getName());
        verify(productRepository).findAllByCustomerIdOrderByCreatedAtDesc(customerId);
    }

}

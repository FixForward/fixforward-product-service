package com.fixforward.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import com.fixforward.product.entity.Brand;
import com.fixforward.product.entity.Product;
import com.fixforward.product.entity.ProductCategory;
import com.fixforward.product.entity.ProductModel;
import com.fixforward.product.repository.ProductCategoryRepository;
import com.fixforward.product.repository.ProductModelRepository;
import com.fixforward.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;

class ProductProviderSnapshotServiceTest {
    private final ProductRepository products = mock(ProductRepository.class);
    private final ProductCategoryRepository categories = mock(ProductCategoryRepository.class);
    private final ProductModelRepository models = mock(ProductModelRepository.class);
    private final ProductHistoryReferenceService history = mock(ProductHistoryReferenceService.class);
    private final ProductService service = new ProductService(products, categories, models, history);

    @Test
    void returnsOnlyProductModelBrandAndWarrantyDetailsForInternalProviderView() {
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();
        Product product = mock(Product.class);
        ProductCategory category = mock(ProductCategory.class);
        ProductModel model = mock(ProductModel.class);
        Brand brand = mock(Brand.class);
        when(products.findById(productId)).thenReturn(Optional.of(product));
        when(product.getId()).thenReturn(productId);
        when(product.getName()).thenReturn("Washing machine");
        when(product.getDescription()).thenReturn("Front-load washer");
        when(product.getCategory()).thenReturn(category);
        when(category.getId()).thenReturn(categoryId);
        when(category.getName()).thenReturn("Laundry");
        when(product.getModel()).thenReturn(model);
        when(model.getId()).thenReturn(modelId);
        when(model.getName()).thenReturn("EcoWash 8kg");
        when(model.getModelNumber()).thenReturn("EW-800");
        when(model.getBrand()).thenReturn(brand);
        when(brand.getName()).thenReturn("FixBrand");
        when(product.getWarrantyStartDate()).thenReturn(LocalDate.parse("2026-01-01"));
        when(product.getWarrantyEndDate()).thenReturn(LocalDate.parse("2028-01-01"));
        when(product.getWarrantyProvider()).thenReturn("Manufacturer");
        when(product.getWarrantyStatus()).thenReturn("ACTIVE");

        var snapshot = service.getProviderSnapshot(productId);

        assertThat(snapshot.productId()).isEqualTo(productId);
        assertThat(snapshot.categoryName()).isEqualTo("Laundry");
        assertThat(snapshot.brandName()).isEqualTo("FixBrand");
        assertThat(snapshot.modelName()).isEqualTo("EcoWash 8kg");
        assertThat(snapshot.modelNumber()).isEqualTo("EW-800");
        assertThat(snapshot.warrantyStatus()).isEqualTo("ACTIVE");
        assertThat(java.util.Arrays.stream(snapshot.getClass().getRecordComponents())
                .map(java.lang.reflect.RecordComponent::getName))
                .doesNotContain("customerId", "ownerId", "serialNumber");
    }
}

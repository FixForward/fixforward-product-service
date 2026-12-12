package com.fixforward.product.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Product and warranty fields safe to share with a provider selected for repair work. */
public record ProductProviderSnapshotResponse(
        UUID productId,
        String productName,
        String description,
        UUID categoryId,
        String categoryName,
        UUID modelId,
        String modelName,
        String modelNumber,
        String brandName,
        LocalDate warrantyStartDate,
        LocalDate warrantyEndDate,
        String warrantyProvider,
        String warrantyStatus) {
}

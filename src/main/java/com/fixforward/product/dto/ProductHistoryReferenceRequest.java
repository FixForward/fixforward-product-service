package com.fixforward.product.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductHistoryReferenceRequest {

    @NotBlank(message = "History type is required")
    @Size(max = 50)
    private String historyType;

    @NotNull(message = "Reference ID is required")
    private UUID referenceId;

    @NotBlank(message = "Source service is required")
    @Size(max = 100)
    private String sourceService;

    @Size(max = 500)
    private String description;

    public String getHistoryType() {
        return historyType;
    }

    public void setHistoryType(String historyType) {
        this.historyType = historyType;
    }

    public UUID getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(UUID referenceId) {
        this.referenceId = referenceId;
    }

    public String getSourceService() {
        return sourceService;
    }

    public void setSourceService(String sourceService) {
        this.sourceService = sourceService;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

package com.fixforward.product.dto;

import java.util.List;

public class ProductPassportResponse {

    private ProductResponse product;

    private List<ProductHistoryReferenceResponse> historyReferences;

    public ProductPassportResponse() {
    }

    public ProductResponse getProduct() {
        return product;
    }

    public void setProduct(ProductResponse product) {
        this.product = product;
    }

    public List<ProductHistoryReferenceResponse> getHistoryReferences() {
        return historyReferences;
    }

    public void setHistoryReferences(
            List<ProductHistoryReferenceResponse> historyReferences) {
        this.historyReferences = historyReferences;
    }
}

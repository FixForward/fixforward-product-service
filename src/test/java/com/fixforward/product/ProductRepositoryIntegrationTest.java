package com.fixforward.product;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.fixforward.product.entity.Product;
import com.fixforward.product.entity.ProductHistoryReference;
import com.fixforward.product.exception.ResourceNotFoundException;
import com.fixforward.product.repository.ProductHistoryReferenceRepository;
import com.fixforward.product.repository.ProductRepository;
import com.fixforward.product.service.ProductHistoryReferenceService;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Database-backed integration tests. These tests start a real PostgreSQL
 * instance, apply every Flyway migration, and exercise the JPA repositories.
 */
@SpringBootTest
@Testcontainers
class ProductRepositoryIntegrationTest {

    private static final String JWT_SECRET =
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("fixforward_product_test")
                    .withUsername("product_test_user")
                    .withPassword("product_test_password");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("fixforward.jwt.secret", () -> JWT_SECRET);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductHistoryReferenceRepository historyRepository;

    @Autowired
    private ProductHistoryReferenceService historyService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayAppliesProductHistorySchema() {
        Integer tableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = current_schema() "
                        + "AND table_name = 'product_history_references'",
                Integer.class);

        assertEquals(1, tableCount);
    }

    @Test
    void persistsProductAndRestrictsLookupToItsOwner() {
        UUID customerId = UUID.randomUUID();
        Product product = saveProduct(customerId);

        Product found = productRepository
                .findByIdAndCustomerId(product.getId(), customerId)
                .orElseThrow();

        assertEquals(product.getId(), found.getId());
        assertEquals(customerId, found.getCustomerId());
        assertNotNull(found.getCreatedAt());

        assertFalse(productRepository.findByIdAndCustomerId(
                product.getId(), UUID.randomUUID()).isPresent());
    }

    @Test
    void databaseRejectsDuplicateSerialNumbers() {
        Product original = new Product();
        original.setName("Original product");
        original.setSerialNumber("FF-IT-DUPLICATE-001");
        original.setCustomerId(UUID.randomUUID());
        productRepository.saveAndFlush(original);

        Product duplicate = new Product();
        duplicate.setName("Duplicate serial product");
        duplicate.setSerialNumber("FF-IT-DUPLICATE-001");
        duplicate.setCustomerId(UUID.randomUUID());

        assertThrows(
                DataIntegrityViolationException.class,
                () -> productRepository.saveAndFlush(duplicate));
    }

    @Test
    void persistsHistoryReferenceOnlyForTheOwningCustomer() {
        UUID customerId = UUID.randomUUID();
        Product product = saveProduct(customerId);
        UUID referenceId = UUID.randomUUID();

        ProductHistoryReference saved = historyService.addHistoryReference(
                product.getId(),
                customerId,
                "REPAIR",
                referenceId,
                "fixforward-repair-request-service",
                "Compressor repaired");

        assertNotNull(saved.getId());
        assertEquals(1, historyRepository.findByProduct_Id(product.getId()).size());

        assertThrows(
                ResourceNotFoundException.class,
                () -> historyService.addHistoryReference(
                        product.getId(),
                        UUID.randomUUID(),
                        "REPAIR",
                        UUID.randomUUID(),
                        "fixforward-repair-request-service",
                        "Unauthorised history write"));
    }

    private Product saveProduct(UUID customerId) {
        Product product = new Product();
        product.setName("Integration Test Refrigerator");
        product.setSerialNumber("FF-IT-" + UUID.randomUUID());
        product.setCustomerId(customerId);
        return productRepository.saveAndFlush(product);
    }
}

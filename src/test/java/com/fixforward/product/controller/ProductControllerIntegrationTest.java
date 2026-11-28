
package com.fixforward.product.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fixforward.product.dto.ProductPassportResponse;
import com.fixforward.product.dto.ProductResponse;
import com.fixforward.product.entity.Product;
import com.fixforward.product.entity.ProductHistoryReference;
import com.fixforward.product.exception.GlobalExceptionHandler;
import com.fixforward.product.exception.ResourceNotFoundException;
import com.fixforward.product.service.ProductHistoryReferenceService;
import com.fixforward.product.service.ProductService;

@WebMvcTest(ProductController.class)
@Import({
        GlobalExceptionHandler.class,
        ProductControllerIntegrationTest.TestSecurityConfiguration.class
})
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductHistoryReferenceService historyService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private UUID customerId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        productId = UUID.randomUUID();
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class TestSecurityConfiguration {

        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http)
                throws Exception {

            http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/api/products/**")
                        .hasAuthority("ROLE_CUSTOMER")
                    .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                    .jwt(jwt -> jwt
                        .jwtAuthenticationConverter(testJwtAuthenticationConverter())));

            return http.build();
        }

        @Bean
        JwtAuthenticationConverter testJwtAuthenticationConverter() {

            JwtGrantedAuthoritiesConverter authoritiesConverter =
                    new JwtGrantedAuthoritiesConverter();

            authoritiesConverter.setAuthoritiesClaimName("roles");
            authoritiesConverter.setAuthorityPrefix("");

            JwtAuthenticationConverter converter =
                    new JwtAuthenticationConverter();

            converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

            return converter;
        }
    }

    private RequestPostProcessor customerJwt() {

        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(token -> token
                        .claim("userId", customerId.toString())
                        .claim("roles", List.of("ROLE_CUSTOMER")))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }

    private ProductResponse sampleProductResponse() {

        ProductResponse response = new ProductResponse();

        response.setId(productId);
        response.setName("Samsung Refrigerator");
        response.setDescription("Double door refrigerator");
        response.setSerialNumber("FF-TEST-001");

        return response;
    }

    @Test
    void registerProductSuccessfully() throws Exception {

        String requestBody = """
                {
                    "name": "Samsung Refrigerator",
                    "description": "Double door refrigerator",
                    "serialNumber": "FF-TEST-001"
                }
                """;

        when(productService.registerProduct(any(), eq(customerId)))
                .thenReturn(sampleProductResponse());

        mockMvc.perform(post("/api/products")
                .with(customerJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name")
                        .value("Samsung Refrigerator"))
                .andExpect(jsonPath("$.serialNumber")
                        .value("FF-TEST-001"));

        verify(productService).registerProduct(any(), eq(customerId));
    }

    @Test
    void getProductSuccessfully() throws Exception {

        when(productService.getProductById(productId, customerId))
                .thenReturn(sampleProductResponse());

        mockMvc.perform(get("/api/products/{productId}", productId)
                .with(customerJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Samsung Refrigerator"));
    }

    @Test
    void updateProductSuccessfully() throws Exception {

        String requestBody = """
                {
                    "name": "Updated Refrigerator",
                    "description": "Updated description",
                    "serialNumber": "FF-TEST-001"
                }
                """;

        ProductResponse response = sampleProductResponse();
        response.setName("Updated Refrigerator");

        when(productService.updateProduct(eq(productId), any(), eq(customerId)))
                .thenReturn(response);

        mockMvc.perform(put("/api/products/{productId}", productId)
                .with(customerJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Updated Refrigerator"));
    }

    @Test
    void getProductPassportSuccessfully() throws Exception {

        ProductPassportResponse passport = new ProductPassportResponse();

        passport.setProduct(sampleProductResponse());
        passport.setHistoryReferences(List.of());

        when(productService.getProductPassport(productId, customerId))
                .thenReturn(passport);

        mockMvc.perform(get(
                "/api/products/{productId}/passport", productId)
                .with(customerJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.product.name")
                        .value("Samsung Refrigerator"))
                .andExpect(jsonPath("$.historyReferences").isArray());
    }

    @Test
    void getProductHistorySuccessfully() throws Exception {

        ProductHistoryReference history = new ProductHistoryReference();

        history.setHistoryType("REPAIR");
        history.setReferenceId(UUID.randomUUID());
        history.setSourceService("fixforward-repair-service");
        history.setDescription("Compressor repaired");
        history.setRecordedAt(LocalDateTime.now());
        history.setProduct(new Product());

        when(historyService.getHistoryReferences(productId, customerId))
                .thenReturn(List.of(history));

        mockMvc.perform(get(
                "/api/products/{productId}/history", productId)
                .with(customerJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].historyType")
                        .value("REPAIR"));
    }

    @Test
    void addProductHistorySuccessfully() throws Exception {

        UUID referenceId = UUID.randomUUID();

        String requestBody = """
                {
                    "historyType": "REPAIR",
                    "referenceId": "%s",
                    "sourceService": "fixforward-repair-service",
                    "description": "Compressor repaired"
                }
                """.formatted(referenceId);

        Product product = new Product();
        product.setName("Samsung Refrigerator");

        ProductHistoryReference history = new ProductHistoryReference();

        history.setProduct(product);
        history.setHistoryType("REPAIR");
        history.setReferenceId(referenceId);
        history.setSourceService("fixforward-repair-service");
        history.setDescription("Compressor repaired");
        history.setRecordedAt(LocalDateTime.now());

        when(historyService.addHistoryReference(
                eq(productId),
                eq(customerId),
                eq("REPAIR"),
                eq(referenceId),
                eq("fixforward-repair-service"),
                eq("Compressor repaired")))
                .thenReturn(history);

        mockMvc.perform(post(
                "/api/products/{productId}/history", productId)
                .with(customerJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.historyType")
                        .value("REPAIR"));

        verify(historyService).addHistoryReference(
                eq(productId),
                eq(customerId),
                eq("REPAIR"),
                eq(referenceId),
                eq("fixforward-repair-service"),
                eq("Compressor repaired"));
    }

    @Test
    void getMissingProductReturnsNotFound() throws Exception {

        when(productService.getProductById(productId, customerId))
                .thenThrow(new ResourceNotFoundException("Product not found"));

        mockMvc.perform(get("/api/products/{productId}", productId)
                .with(customerJwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Product not found"));
    }

    @Test
    void registerProductWithMissingRequiredFieldsReturnsBadRequest()
            throws Exception {

        String requestBody = """
                {
                    "description": "Missing required fields"
                }
                """;

        mockMvc.perform(post("/api/products")
                .with(customerJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").exists())
                .andExpect(jsonPath("$.serialNumber").exists());
    }

    @Test
    void requestWithoutAuthenticationIsRejected() throws Exception {

        mockMvc.perform(get("/api/products/{productId}", productId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithProviderRoleIsForbidden() throws Exception {

        mockMvc.perform(get("/api/products/{productId}", productId)
                .with(SecurityMockMvcRequestPostProcessors.jwt()
                        .jwt(token -> token
                                .claim("userId", customerId.toString())
                                .claim("roles", List.of("ROLE_PROVIDER")))
                        .authorities(
                                new SimpleGrantedAuthority("ROLE_PROVIDER"))))
                .andExpect(status().isForbidden());
    }
}

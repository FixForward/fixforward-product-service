package com.fixforward.product.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

class SecurityConfigTest {

    private final SecurityConfig securityConfig = new SecurityConfig();

    @Test
    void mapsIdentityCustomerRoleWithoutAddingAnAuthorityPrefix() {
        Jwt jwt = jwtWithRoles(List.of("ROLE_CUSTOMER"));

        assertThat(authorities(jwt)).contains("ROLE_CUSTOMER");
    }

    @Test
    void doesNotGrantAnyRoleWhenRolesClaimIsAbsent() {
        Jwt jwt = Jwt.withTokenValue("token-without-roles")
                .header("alg", "RS256")
                .subject("service@example.invalid")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        assertThat(authorities(jwt))
                .noneMatch(authority -> authority.startsWith("ROLE_"));
    }

    @Test
    void preservesMultipleExplicitRoles() {
        Jwt jwt = jwtWithRoles(List.of("ROLE_PROVIDER", "ROLE_ADMIN"));

        assertThat(authorities(jwt))
                .contains("ROLE_PROVIDER", "ROLE_ADMIN");
    }

    private List<String> authorities(Jwt jwt) {
        JwtAuthenticationConverter converter = securityConfig.jwtAuthenticationConverter();
        return converter.convert(jwt).getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .toList();
    }

    private Jwt jwtWithRoles(List<String> roles) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "RS256")
                .subject("user@example.invalid")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("roles", roles)
                .build();
    }
}

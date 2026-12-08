package com.fixforward.product.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Production customer tokens are RS256 and are verified using Identity JWKS.
 * An explicit opt-in HS256 decoder is retained only for controlled legacy
 * migration/test environments; it is disabled by default.
 */
@Configuration
public class JwtConfig {
    private static final Pattern ALG_PATTERN =
            Pattern.compile("\\\"alg\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${fixforward.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${fixforward.jwt.issuer}") String issuer,
            @Value("${fixforward.jwt.audience}") String audience,
            @Value("${fixforward.jwt.legacy-hs256-enabled:false}") boolean legacyHs256Enabled,
            @Value("${fixforward.jwt.secret:}") String legacySecret) {

        OAuth2TokenValidator<Jwt> validator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                (OAuth2TokenValidator<Jwt>) jwt -> jwt.getAudience().contains(audience)
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(
                                new OAuth2Error("invalid_token", "Invalid audience", null)));

        NimbusJwtDecoder rs256 = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        rs256.setJwtValidator(validator);

        JwtDecoder legacyDecoder = null;
        if (legacyHs256Enabled) {
            if (legacySecret == null || legacySecret.isBlank()) {
                throw new IllegalStateException("JWT_SECRET is required when legacy HS256 is enabled");
            }
            byte[] key = Base64.getDecoder().decode(legacySecret);
            if (key.length < 32) {
                throw new IllegalArgumentException("Legacy JWT secret must contain at least 32 bytes");
            }
            NimbusJwtDecoder hs256 = NimbusJwtDecoder.withSecretKey(
                    new SecretKeySpec(key, "HmacSHA256"))
                    .macAlgorithm(MacAlgorithm.HS256).build();
            // The synthetic Postman tokens used only in CI predate issuer/audience claims.
            // Keep this compatibility path opt-in and disabled in production.
            hs256.setJwtValidator(JwtValidators.createDefault());
            legacyDecoder = hs256;
        }
        final JwtDecoder legacy = legacyDecoder;

        return token -> {
            try {
                String[] parts = token.split("\\.");
                if (parts.length != 3) throw new JwtException("Malformed JWT");
                String header = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
                Matcher matcher = ALG_PATTERN.matcher(header);
                if (!matcher.find()) throw new JwtException("JWT header has no algorithm");
                String algorithm = matcher.group(1);
                if ("RS256".equals(algorithm)) return rs256.decode(token);
                if ("HS256".equals(algorithm) && legacy != null) return legacy.decode(token);
                throw new JwtException("Unsupported JWT signing algorithm");
            } catch (JwtException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new JwtException("Unable to decode JWT header", ex);
            }
        };
    }
}

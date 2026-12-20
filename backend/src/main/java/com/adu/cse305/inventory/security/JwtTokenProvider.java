/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: JwtTokenProvider.java - RFC 7519 HS256 JWT token issuer and validator for role-scoped sessions (TSK-101)
 */
package com.adu.cse305.inventory.security;

import com.adu.cse305.inventory.entity.WarehouseStaff;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Issues and verifies HMAC-SHA256 signed JWT Bearer tokens containing employeeNumber and role claims.
 */
@Component
public class JwtTokenProvider {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final byte[] secretBytes;
    private final long expirationMs;
    private final ObjectMapper objectMapper;

    public JwtTokenProvider(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs,
            ObjectMapper objectMapper) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMs = expirationMs;
        this.objectMapper = objectMapper;
    }

    /**
     * Generates a signed HS256 JWT token scoped to the authenticated WarehouseStaff employee.
     */
    public String generateToken(WarehouseStaff staff) {
        try {
            long issuedAtEpochSec = Instant.now().getEpochSecond();
            long expiresAtEpochSec = issuedAtEpochSec + Math.max(1L, expirationMs / 1000L);

            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", staff.getEmployeeNumber());
            payload.put("staffId", staff.getId());
            payload.put("fullName", staff.getFullName());
            payload.put("role", staff.getRole().name());
            payload.put("iat", issuedAtEpochSec);
            payload.put("exp", expiresAtEpochSec);

            String encodedHeader = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(header));
            String encodedPayload = URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = encodedHeader + "." + encodedPayload;
            String signature = URL_ENCODER.encodeToString(computeHmacSha256(signingInput));

            return signingInput + "." + signature;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate JWT session token.", ex);
        }
    }

    /**
     * Validates token structure, HMAC-SHA256 signature, and expiration timestamp.
     */
    public boolean validateToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return false;
        }
        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSignature = computeHmacSha256(signingInput);
            byte[] providedSignature = URL_DECODER.decode(parts[2]);

            if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
                return false;
            }

            Map<String, Object> claims = parseClaims(parts[1]);
            Object expClaim = claims.get("exp");
            Object subClaim = claims.get("sub");
            if (!(expClaim instanceof Number expNumber) || !(subClaim instanceof String sub) || sub.isBlank()) {
                return false;
            }
            return Instant.now().getEpochSecond() < expNumber.longValue();
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * Extracts the subject (employeeNumber) from a validated JWT token.
     */
    public String extractEmployeeNumber(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid JWT token format.");
        }
        try {
            Map<String, Object> claims = parseClaims(parts[1]);
            return String.valueOf(claims.get("sub"));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Unable to read JWT claims.", ex);
        }
    }

    private Map<String, Object> parseClaims(String encodedPayload) throws Exception {
        byte[] decodedBytes = URL_DECODER.decode(encodedPayload);
        return objectMapper.readValue(decodedBytes, new TypeReference<>() {
        });
    }

    private byte[] computeHmacSha256(String data) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }
}

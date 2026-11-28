package com.starlight.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JwtValidatorTest {

    private static final String TEST_SECRET = "StarlightStaysSecretKeyForJWTSigningUniversityProject2026SecureKey!";
    private JwtValidator jwtValidator;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        jwtValidator = new JwtValidator(TEST_SECRET);
        signingKey = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    }

    private String buildToken(String username, Long userId, String role, long expirationMillis, SecretKey key) {
        Map<String, Object> claims = new HashMap<>();
        if (userId != null) claims.put("userId", userId);
        if (role != null) claims.put("role", role);

        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claims(claims)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMillis))
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Phase 2: Valid JWT with correct signature and claims validates successfully")
    void testValidateToken_Valid() {
        String token = buildToken("alice", 1L, "GUEST", 3600000, signingKey);

        assertTrue(jwtValidator.validateToken(token));
        assertEquals("alice", jwtValidator.extractUsername(token));
        assertEquals(1L, jwtValidator.extractUserId(token));
        assertEquals("GUEST", jwtValidator.extractRole(token));
    }

    @Test
    @DisplayName("Phase 2: Expired JWT is rejected")
    void testValidateToken_Expired() {
        // Expiration in the past (-10 seconds)
        String token = buildToken("alice", 1L, "GUEST", -10000, signingKey);

        assertFalse(jwtValidator.validateToken(token));
    }

    @Test
    @DisplayName("Phase 2: Malformed token string is rejected")
    void testValidateToken_Malformed() {
        assertFalse(jwtValidator.validateToken("not.a.valid.jwt.token"));
        assertFalse(jwtValidator.validateToken(""));
        assertFalse(jwtValidator.validateToken(null));
    }

    @Test
    @DisplayName("Phase 2: Tampered payload is rejected by signature verification")
    void testValidateToken_Tampered() {
        String token = buildToken("alice", 1L, "GUEST", 3600000, signingKey);
        // Tamper with the token characters
        String tampered = token.substring(0, token.length() - 5) + "abcde";

        assertFalse(jwtValidator.validateToken(tampered));
    }

    @Test
    @DisplayName("Phase 2: Token signed with untrusted secret key is rejected")
    void testValidateToken_InvalidSignature() {
        SecretKey untrustedKey = Keys.hmacShaKeyFor("UntrustedKeyWithAtLeast32BytesForHMACSignaturesSecure!".getBytes(StandardCharsets.UTF_8));
        String token = buildToken("alice", 1L, "GUEST", 3600000, untrustedKey);

        assertFalse(jwtValidator.validateToken(token));
    }

    @Test
    @DisplayName("Phase 2: Token missing role claim is rejected")
    void testValidateToken_MissingRole() {
        String token = buildToken("alice", 1L, null, 3600000, signingKey);

        assertFalse(jwtValidator.validateToken(token));
    }

    @Test
    @DisplayName("Regression: User Service generated token with shared secret validates successfully in Gateway")
    void testValidateToken_UserServiceGeneratedToken() {
        // User Service claim structure
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 42L);
        claims.put("email", "guest@starlight.com");
        claims.put("role", "GUEST");
        claims.put("fullName", "Guest User");

        Date now = new Date();
        String token = Jwts.builder()
                .subject("guest_user")
                .claims(claims)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 86400000))
                .signWith(signingKey)
                .compact();

        assertTrue(jwtValidator.validateToken(token));
        assertEquals("guest_user", jwtValidator.extractUsername(token));
        assertEquals(42L, jwtValidator.extractUserId(token));
        assertEquals("GUEST", jwtValidator.extractRole(token));
    }

    @Test
    @DisplayName("Regression: Token signed with old divergent hex secret key is rejected by Gateway")
    void testValidateToken_OldMismatchedKeyRejected() {
        SecretKey oldKey = Keys.hmacShaKeyFor("404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970".getBytes(StandardCharsets.UTF_8));
        String token = buildToken("guest", 42L, "GUEST", 86400000, oldKey);

        assertFalse(jwtValidator.validateToken(token));
    }
}

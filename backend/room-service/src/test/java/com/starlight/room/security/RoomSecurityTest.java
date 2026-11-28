package com.starlight.room.security;

import com.starlight.room.exception.ForbiddenAccessException;
import com.starlight.room.exception.UnauthorizedException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RoomSecurityTest {

    private static final String JWT_SECRET = "StarlightStaysSecretKeyForJWTSigningUniversityProject2026SecureKey!";
    private static final String GATEWAY_SECRET = "StarlightInternalGatewayTrustToken2026Secure!";

    private JwtTokenValidator jwtTokenValidator;
    private SecurityInterceptor securityInterceptor;

    @BeforeEach
    void setUp() {
        jwtTokenValidator = new JwtTokenValidator(JWT_SECRET);
        securityInterceptor = new SecurityInterceptor(jwtTokenValidator, GATEWAY_SECRET);
        UserContext.clear();
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private String generateToken(Long userId, String username, String role, long validityMs) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(username)
                .claims(Map.of("userId", userId, "role", role))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + validityMs))
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Public endpoint: Browsing properties is permitted without authentication")
    void testPublicEndpoint_GetProperties_Permitted() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/properties");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
    }

    @Test
    @DisplayName("Direct access: POST /api/properties without authentication throws UnauthorizedException")
    void testCreateProperty_MissingAuth_ThrowsUnauthorized() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/properties");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(UnauthorizedException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
    }

    @Test
    @DisplayName("Direct access: Forged X-User-Role: ADMIN header without Gateway secret is ignored and rejected")
    void testCreateProperty_ForgedHeader_ThrowsUnauthorized() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/properties");
        request.addHeader("X-User-Role", "ADMIN");
        request.addHeader("X-User-Id", "1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(UnauthorizedException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
        assertNull(UserContext.getCurrentUser());
    }

    @Test
    @DisplayName("RBAC: Guest user attempting POST /api/properties receives 403 Forbidden")
    void testCreateProperty_AsGuest_ThrowsForbidden() {
        String token = generateToken(10L, "guest1", "GUEST", 3600000);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/properties");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(ForbiddenAccessException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
    }

    @Test
    @DisplayName("RBAC: Staff user attempting POST /api/properties receives 403 Forbidden")
    void testCreateProperty_AsStaff_ThrowsForbidden() {
        String token = generateToken(5L, "staff1", "STAFF", 3600000);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/properties");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(ForbiddenAccessException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
    }

    @Test
    @DisplayName("RBAC: Admin user attempting POST /api/properties is allowed")
    void testCreateProperty_AsAdmin_Allowed() {
        String token = generateToken(1L, "admin", "ADMIN", 3600000);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/properties");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
        assertEquals("ADMIN", UserContext.getRole());
    }

    @Test
    @DisplayName("RBAC: Guest attempting PATCH /api/rooms/101/status receives 403 Forbidden")
    void testUpdateRoomStatus_AsGuest_ThrowsForbidden() {
        String token = generateToken(10L, "guest1", "GUEST", 3600000);
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/rooms/101/status");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(ForbiddenAccessException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
    }

    @Test
    @DisplayName("RBAC: Staff user attempting PATCH /api/rooms/101/status is allowed")
    void testUpdateRoomStatus_AsStaff_Allowed() {
        String token = generateToken(5L, "staff1", "STAFF", 3600000);
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/rooms/101/status");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
        assertEquals("STAFF", UserContext.getRole());
    }

    @Test
    @DisplayName("Gateway forwarding: Request with valid Gateway secret and ADMIN role is trusted and allowed")
    void testGatewayForwarded_Admin_Allowed() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/properties");
        request.addHeader("X-Gateway-Auth", GATEWAY_SECRET);
        request.addHeader("X-User-Id", "1");
        request.addHeader("X-User-Name", "admin");
        request.addHeader("X-User-Role", "ADMIN");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
        assertEquals(1L, UserContext.getUserId());
        assertEquals("admin", UserContext.getUsername());
        assertEquals("ADMIN", UserContext.getRole());
    }
}

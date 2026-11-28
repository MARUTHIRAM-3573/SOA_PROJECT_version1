package com.starlight.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthenticationFilterTest {

    private static final String TEST_SECRET = "StarlightStaysSecretKeyForJWTSigningUniversityProject2026SecureKey!";
    private AuthenticationFilter filter;
    private SecretKey signingKey;
    private GatewayFilterChain chain;

    @BeforeEach
    void setUp() {
        JwtValidator jwtValidator = new JwtValidator(TEST_SECRET);
        filter = new AuthenticationFilter(jwtValidator, "StarlightInternalGatewayTrustToken2026Secure!");
        signingKey = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
        chain = mock(GatewayFilterChain.class);
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());
    }

    private String createToken(String username, Long userId, String role, long expirationMillis) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("role", role);
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claims(claims)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMillis))
                .signWith(signingKey)
                .compact();
    }

    @Test
    @DisplayName("Phase 2: Public route (/api/auth/login) passes without token")
    void testPublicRoute_PassesWithoutToken() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/auth/login")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(any(ServerWebExchange.class));
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Phase 2: Protected route (/api/bookings) without token returns HTTP 401 Unauthorized")
    void testProtectedRoute_MissingToken_Returns401() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/bookings")
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain, never()).filter(any(ServerWebExchange.class));
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Phase 2: Protected route with expired token returns HTTP 401 Unauthorized")
    void testProtectedRoute_ExpiredToken_Returns401() {
        String expiredToken = createToken("guest", 1L, "GUEST", -5000);
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/bookings")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain, never()).filter(any(ServerWebExchange.class));
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Phase 2: Client spoofed headers (X-User-Role: ADMIN) are stripped by Gateway")
    void testSpoofedHeaders_AreStripped() {
        String guestToken = createToken("regular_guest", 5L, "GUEST", 3600000);
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/bookings")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + guestToken)
                .header("X-User-Role", "ADMIN") // Client tries to spoof ADMIN
                .header("X-User-Id", "999")     // Client tries to spoof User ID 999
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(captor.capture());
        ServerWebExchange captured = captor.getValue();

        // The forwarded request must have the REAL claims from the token, not the spoofed ones!
        assertEquals("GUEST", captured.getRequest().getHeaders().getFirst("X-User-Role"));
        assertEquals("5", captured.getRequest().getHeaders().getFirst("X-User-Id"));
        assertEquals("regular_guest", captured.getRequest().getHeaders().getFirst("X-User-Name"));
    }

    @Test
    @DisplayName("Phase 3: Guest attempting Admin endpoint (POST /api/properties) returns HTTP 403 Forbidden")
    void testAdminEndpoint_GuestRole_Returns403() {
        String guestToken = createToken("guest", 1L, "GUEST", 3600000);
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/properties")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + guestToken)
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain, never()).filter(any(ServerWebExchange.class));
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Phase 3: Admin calling Admin endpoint (POST /api/properties) is allowed through")
    void testAdminEndpoint_AdminRole_Allowed() {
        String adminToken = createToken("admin", 10L, "ADMIN", 3600000);
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/properties")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain, times(1)).filter(any(ServerWebExchange.class));
        assertNull(exchange.getResponse().getStatusCode());
    }
}

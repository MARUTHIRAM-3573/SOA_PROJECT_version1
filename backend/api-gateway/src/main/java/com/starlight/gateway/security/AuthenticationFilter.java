package com.starlight.gateway.security;

import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class AuthenticationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationFilter.class);
    private static final AntPathMatcher pathMatcher = new AntPathMatcher();

    private final JwtValidator jwtValidator;
    private final String internalSecret;

    public AuthenticationFilter(
            JwtValidator jwtValidator,
            @Value("${gateway.internal.secret:StarlightInternalGatewayTrustToken2026Secure!}") String internalSecret) {
        this.jwtValidator = jwtValidator;
        this.internalSecret = internalSecret;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        // 1. Strip any client-supplied spoofing headers before any processing
        ServerHttpRequest.Builder requestBuilder = request.mutate()
                .headers(httpHeaders -> {
                    httpHeaders.remove("X-User-Id");
                    httpHeaders.remove("X-User-Name");
                    httpHeaders.remove("X-User-Role");
                    httpHeaders.remove("X-Gateway-Auth");
                });

        // 2. Identify Public Endpoints
        if (isPublicEndpoint(path, method)) {
            // If client optionally provided a valid token, extract and propagate identity; otherwise pass cleanly
            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                if (jwtValidator.validateToken(token)) {
                    Claims claims = jwtValidator.extractAllClaims(token);
                    propagateIdentity(requestBuilder, claims);
                }
            }
            requestBuilder.header("X-Gateway-Auth", internalSecret);
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        }

        // 3. For Protected Endpoints: Token is Mandatory
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Unauthorized access blocked at Gateway: Missing or malformed Authorization header for path: {}", path);
            return onError(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Missing or malformed Authorization header. Bearer token required.");
        }

        String token = authHeader.substring(7);
        if (!jwtValidator.validateToken(token)) {
            log.warn("Unauthorized access blocked at Gateway: Invalid or expired JWT token for path: {}", path);
            return onError(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid, expired, or tampered JWT token.");
        }

        Claims claims;
        try {
            claims = jwtValidator.extractAllClaims(token);
        } catch (Exception e) {
            return onError(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Failed to parse authentication claims.");
        }

        String role = claims.get("role") != null ? claims.get("role").toString() : "";

        // 4. Role-Based Authorization at Gateway Level
        if (isAdminOnlyEndpoint(path, method) && !"ADMIN".equalsIgnoreCase(role)) {
            log.warn("Forbidden access blocked at Gateway: User '{}' with role '{}' attempted Admin endpoint: {} {}",
                    claims.getSubject(), role, method, path);
            return onError(exchange, HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied: Administrator privileges required.");
        }

        if (isStaffOrAdminEndpoint(path, method) && !"STAFF".equalsIgnoreCase(role) && !"ADMIN".equalsIgnoreCase(role)) {
            log.warn("Forbidden access blocked at Gateway: User '{}' with role '{}' attempted Staff/Admin endpoint: {} {}",
                    claims.getSubject(), role, method, path);
            return onError(exchange, HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied: Staff or Administrator privileges required.");
        }

        // 5. Propagate trusted identity headers and internal gateway secret downstream
        propagateIdentity(requestBuilder, claims);
        requestBuilder.header("X-Gateway-Auth", internalSecret);

        return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
    }

    private void propagateIdentity(ServerHttpRequest.Builder builder, Claims claims) {
        if (claims.get("userId") != null) {
            builder.header("X-User-Id", String.valueOf(claims.get("userId")));
        }
        if (claims.getSubject() != null) {
            builder.header("X-User-Name", claims.getSubject());
        }
        if (claims.get("role") != null) {
            builder.header("X-User-Role", String.valueOf(claims.get("role")));
        }
    }

    private boolean isPublicEndpoint(String path, HttpMethod method) {
        // Auth endpoints (login, register)
        if (pathMatcher.match("/api/auth/**", path)) {
            return true;
        }
        // Actuator health/info
        if (pathMatcher.match("/actuator/**", path)) {
            return true;
        }
        // Availability engine search
        if (pathMatcher.match("/api/availability/**", path)) {
            return true;
        }
        // Browsing properties, room types, and physical rooms is publicly readable
        if (method == HttpMethod.GET) {
            if (pathMatcher.match("/api/properties/**", path) ||
                pathMatcher.match("/api/room-types/**", path) ||
                pathMatcher.match("/api/rooms/**", path)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAdminOnlyEndpoint(String path, HttpMethod method) {
        // Property mutations: POST, PUT, DELETE
        if (pathMatcher.match("/api/properties/**", path) && (method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.DELETE)) {
            return true;
        }
        // Room type mutations: POST, PUT, DELETE
        if (pathMatcher.match("/api/room-types/**", path) && (method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.DELETE)) {
            return true;
        }
        // Room creation and deletion
        if (pathMatcher.match("/api/rooms", path) && method == HttpMethod.POST) {
            return true;
        }
        if (pathMatcher.match("/api/rooms/**", path) && method == HttpMethod.DELETE) {
            return true;
        }
        // Role assignment
        if (pathMatcher.match("/api/users/*/role", path)) {
            return true;
        }
        return false;
    }

    private boolean isStaffOrAdminEndpoint(String path, HttpMethod method) {
        // Room operational status update (ACTIVE <-> MAINTENANCE)
        if (pathMatcher.match("/api/rooms/*/status", path) && (method == HttpMethod.PATCH || method == HttpMethod.PUT)) {
            return true;
        }
        // View all users
        if (path.equals("/api/users") && method == HttpMethod.GET) {
            return true;
        }
        // View all bookings across all users
        if (path.equals("/api/bookings") && method == HttpMethod.GET) {
            return true;
        }
        return false;
    }

    private Mono<Void> onError(ServerWebExchange exchange, HttpStatus status, String errorCode, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                LocalDateTime.now(),
                status.value(),
                errorCode,
                message.replace("\"", "\\\""),
                exchange.getRequest().getURI().getPath()
        );

        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100; // High priority in filter chain
    }
}

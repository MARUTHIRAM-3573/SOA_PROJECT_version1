package com.starlight.room.security;

import com.starlight.room.exception.ForbiddenAccessException;
import com.starlight.room.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class SecurityInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(SecurityInterceptor.class);
    private static final AntPathMatcher pathMatcher = new AntPathMatcher();

    private final JwtTokenValidator jwtTokenValidator;
    private final String internalSecret;

    public SecurityInterceptor(
            JwtTokenValidator jwtTokenValidator,
            @Value("${gateway.internal.secret:StarlightInternalGatewayTrustToken2026Secure!}") String internalSecret) {
        this.jwtTokenValidator = jwtTokenValidator;
        this.internalSecret = internalSecret;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        String method = request.getMethod();

        // 1. Resolve Identity and Trust Model
        String gatewayAuth = request.getHeader("X-Gateway-Auth");
        if (internalSecret.equals(gatewayAuth)) {
            // Forwarded by API Gateway with verified internal trust token
            String userIdStr = request.getHeader("X-User-Id");
            String username = request.getHeader("X-User-Name");
            String role = request.getHeader("X-User-Role");

            if (userIdStr != null && role != null) {
                try {
                    Long userId = Long.parseLong(userIdStr);
                    UserContext.setCurrentUser(userId, username, role);
                } catch (NumberFormatException ignored) {}
            }
        } else {
            // Direct backend access (port 8082 direct call):
            // Disregard any client-forged X-User-* headers; only accept verified Bearer JWT
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                if (jwtTokenValidator.validateToken(token)) {
                    Claims claims = jwtTokenValidator.extractAllClaims(token);
                    Long userId = null;
                    Object uidObj = claims.get("userId");
                    if (uidObj instanceof Number num) {
                        userId = num.longValue();
                    } else if (uidObj != null) {
                        try {
                            userId = Long.parseLong(uidObj.toString());
                        } catch (NumberFormatException ignored) {}
                    }
                    String username = claims.getSubject();
                    String role = claims.get("role") != null ? claims.get("role").toString() : null;
                    UserContext.setCurrentUser(userId, username, role);
                }
            }
        }

        // 2. Public vs Protected endpoints
        if (isPublicEndpoint(uri, method)) {
            return true;
        }

        // Protected endpoints require valid authenticated user
        if (!UserContext.hasUser()) {
            throw new UnauthorizedException("Authentication required: Missing or invalid token");
        }

        // 3. Role-Based Authorization
        if (isAdminOnlyEndpoint(uri, method) && !UserContext.isAdmin()) {
            log.warn("Forbidden access: User '{}' with role '{}' attempted Admin endpoint: {} {}",
                    UserContext.getUsername(), UserContext.getRole(), method, uri);
            throw new ForbiddenAccessException("Access denied: Administrator privileges required");
        }

        if (isStaffOrAdminEndpoint(uri, method) && !UserContext.isStaff() && !UserContext.isAdmin()) {
            log.warn("Forbidden access: User '{}' with role '{}' attempted Staff endpoint: {} {}",
                    UserContext.getUsername(), UserContext.getRole(), method, uri);
            throw new ForbiddenAccessException("Access denied: Staff or Administrator privileges required");
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean isPublicEndpoint(String uri, String method) {
        if (pathMatcher.match("/actuator/**", uri)) {
            return true;
        }
        // Catalog browsing is publicly readable
        if ("GET".equalsIgnoreCase(method)) {
            if (pathMatcher.match("/api/properties/**", uri) ||
                pathMatcher.match("/api/room-types/**", uri) ||
                pathMatcher.match("/api/rooms/**", uri)) {
                return true;
            }
        }
        return false;
    }

    private boolean isAdminOnlyEndpoint(String uri, String method) {
        // Property mutations: POST, PUT, DELETE
        if (pathMatcher.match("/api/properties/**", uri) &&
                ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))) {
            return true;
        }
        // Room type mutations: POST, PUT, DELETE
        if (pathMatcher.match("/api/room-types/**", uri) &&
                ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))) {
            return true;
        }
        // Room creation and deletion
        if (pathMatcher.match("/api/rooms", uri) && "POST".equalsIgnoreCase(method)) {
            return true;
        }
        if (pathMatcher.match("/api/rooms/**", uri) && "DELETE".equalsIgnoreCase(method)) {
            return true;
        }
        return false;
    }

    private boolean isStaffOrAdminEndpoint(String uri, String method) {
        // Operational room status update (ACTIVE <-> MAINTENANCE)
        if (pathMatcher.match("/api/rooms/*/status", uri) &&
                ("PATCH".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method))) {
            return true;
        }
        return false;
    }
}

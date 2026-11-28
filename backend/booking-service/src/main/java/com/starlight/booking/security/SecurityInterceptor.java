package com.starlight.booking.security;

import com.starlight.booking.exception.ForbiddenAccessException;
import com.starlight.booking.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
            // Request passed through Gateway with verified credentials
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
            // Direct backend access (port 8083 direct call):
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

        // 3. Role-based endpoint constraints
        // Listing all bookings across all users is restricted to STAFF and ADMIN
        if ("/api/bookings".equals(uri) && "GET".equalsIgnoreCase(method)) {
            if (UserContext.isGuest()) {
                throw new ForbiddenAccessException("Access denied: Staff or Administrator privileges required to list all bookings");
            }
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
        if (pathMatcher.match("/api/availability/**", uri)) {
            return true;
        }
        return false;
    }
}

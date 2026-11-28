package com.starlight.booking.security;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FeignClientInterceptor implements RequestInterceptor {

    private final String internalSecret;

    public FeignClientInterceptor(
            @Value("${gateway.internal.secret:StarlightInternalGatewayTrustToken2026Secure!}") String internalSecret) {
        this.internalSecret = internalSecret;
    }

    @Override
    public void apply(RequestTemplate template) {
        template.header("X-Gateway-Auth", internalSecret);
        if (UserContext.hasUser()) {
            template.header("X-User-Id", String.valueOf(UserContext.getUserId()));
            if (UserContext.getUsername() != null) {
                template.header("X-User-Name", UserContext.getUsername());
            }
            if (UserContext.getRole() != null) {
                template.header("X-User-Role", UserContext.getRole());
            }
        }
    }
}

package com.yugo.trip.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignClientConfig implements RequestInterceptor {

    /** Shared secret for service-to-service endpoints (wallet hold settle, token verify). */
    @Value("${internal.api.secret:}")
    private String internalSecret;

    @Override
    public void apply(RequestTemplate template) {
        template.header("Accept", "application/json");

        // Internal-only endpoints are guarded by this header, not by a user token —
        // without it wallet settle returns 403 and every ticket fare fails.
        if (internalSecret != null && !internalSecret.isBlank()) {
            template.header("X-Internal-Secret", internalSecret);
        }

        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return;
        }

        HttpServletRequest request = attrs.getRequest();
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            template.header("Authorization", authHeader);
        }
    }
}

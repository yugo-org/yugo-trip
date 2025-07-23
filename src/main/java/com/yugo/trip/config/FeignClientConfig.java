package com.yugo.trip.config;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import feign.RequestTemplate;
import feign.RequestInterceptor;

@Configuration
public class FeignClientConfig implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        var context = SecurityContextHolder.getContext();
        if (context == null || context.getAuthentication() == null) {
            System.out.println("Feign interceptor: no authentication context available");
            return;
        }
        template.header("Accept", "application/json");

        var auth = context.getAuthentication();
        var token = auth.getCredentials() != null ? auth.getCredentials().toString() : null;

        if (token != null && !token.isEmpty()) {
            template.header("Authorization", "Bearer " + token);
        }
    }
}


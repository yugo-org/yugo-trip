package com.yugo.trip.config;

import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import com.yugo.trip.exception.ResourceNotFoundException;

public class FeignConfig {

    @Value("${internal.api.secret:changeme-internal-secret}")
    private String internalSecret;

    @Bean
    public RequestInterceptor requestInterceptor() {
        return template -> {
            template.header("X-Internal-Request", "true");
            template.header("X-Internal-Secret", internalSecret);
        };
    }

    @Bean
    public ErrorDecoder errorDecoder() {
        return (methodKey, response) -> {
            if (response.status() == 404) {
                return new ResourceNotFoundException("Remote resource not found");
            }
            return new RuntimeException("Service call failed");
        };
    }
}
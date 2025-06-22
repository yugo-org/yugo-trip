package com.yugo.trip.config;

import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import com.yugo.trip.exception.ResourceNotFoundException;

public class FeignConfig {
    @Bean
    public RequestInterceptor requestInterceptor() {
        return template -> template.header("X-Internal-Request", "true");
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
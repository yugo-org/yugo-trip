package com.yugo.trip.client;

import com.yugo.trip.entity.enums.UserType;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "auth-service", url = "${external.services.auth.url}")
public interface AuthServiceClient {
    @GetMapping("/users/{userId}/validate")
    boolean validateUser(@PathVariable UUID userId);

    @GetMapping("/users/{userId}/type")
    UserType getUserType(@PathVariable UUID userId);

//    boolean validateUser(java.util.UUID userId);
}

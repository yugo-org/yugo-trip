package com.yugo.trip.client;

import com.yugo.common.dto.auth.UserResponse;
import com.yugo.common.dto.auth.UserValidationResponse;
import com.yugo.common.enums.Role;
import com.yugo.common.enums.UserType;
import jakarta.validation.constraints.NotNull;
import org.springframework.cloud.openfeign.FeignClient;
import com.yugo.trip.config.FeignClientConfig;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;


import java.util.List;
import java.util.UUID;

@FeignClient(
        name = "auth-service",
        url = "${external.services.auth.url}"
)
@Component
public interface AuthServiceClient {
    @GetMapping("/api/v1/users/{userId}/validate")
    boolean validateUser(
            @PathVariable ("userId") UUID userId,
            @RequestHeader("Authorization") String authorizationHeader
    );

    @GetMapping("/api/v1/users/{userId}/type")
    UserType getUserType(
            @PathVariable("userId") UUID userId,
            @RequestHeader("Authorization") String token

    );

    @GetMapping("/api/v1/users/{userId}")
    ResponseEntity<UserResponse> getUserDetails(
            @PathVariable("userId") UUID userId
    );

    @GetMapping("/api/v1/auth/validate")
    UserValidationResponse validateToken(
            @RequestHeader("Authorization") String token,
            @RequestParam(name = "requiredRoles", required = false) List<Role> requiredRoles
    );


    @GetMapping("/api/v1/users/{userId}/validate")
    Boolean validateUser(@NotNull(message = "Operator ID is required") @PathVariable UUID userId);

    @GetMapping("/api/v1/users/ids")
    List<UserResponse> getUserDetails(@RequestParam("userIds") List<UUID> userIds);
}

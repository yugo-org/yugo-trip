package com.yugo.trip.client;

import com.yugo.common.dto.token.TokenRequest;
import com.yugo.common.dto.token.TokenResponse;
import com.yugo.common.dto.token.device.DeviceRegisterResponse;
import com.yugo.common.dto.token.device.TapDeviceDTO;
import com.yugo.trip.config.FeignClientConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.yugo.trip.config.FeignErrorDecoderConfig;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@FeignClient(
        name = "yugo-token",
        url = "${external.services.token.url}",
        configuration = {FeignErrorDecoderConfig.class, FeignClientConfig.class}
)
public interface TokenServiceClient {

//    @GetMapping("/api/devices/{deviceId}")
//    DeviceRegisterResponse getDevice(@PathVariable UUID deviceId);

    @PostMapping("/api/token/validate")
    TokenResponse validateToken(@RequestBody TokenRequest request);

    /** Verify a passenger ticket (HOLD) token — signature, type and expiry. */
    @PostMapping("/api/token/hold/verify")
    com.yugo.trip.dto.response.TicketClaims verifyTicket(@RequestBody Map<String, String> body);

    /** Validate a one-shot QR token; returns the passenger id. */
    @PostMapping("/api/token/qr/validate")
    Map<String, Object> validateQr(@RequestBody Map<String, String> body);

    @GetMapping("/api/devices/{vehicleId}")
    TapDeviceDTO getDevicesByVehicleId(@PathVariable UUID vehicleId);

    @GetMapping("/api/devices/device/{deviceId}")
    TapDeviceDTO getDeviceByDeviceId(@PathVariable String deviceId);


}

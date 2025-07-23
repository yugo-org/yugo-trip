package com.yugo.trip.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.Util;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
public class FeignErrorDecoderConfig {

    @Bean
    public ErrorDecoder errorDecoder() {
        return new CustomFeignErrorDecoder();
    }

    public static class CustomFeignErrorDecoder implements ErrorDecoder {

        private final ObjectMapper objectMapper = new ObjectMapper();

        @Override
        public Exception decode(String methodKey, Response response) {
            String rawBody = "";
            String message = "Unknown error";
            System.out.println("body = " + response.body());

            try {
                if (response.body() != null) {
                    String body = Util.toString(response.body().asReader(StandardCharsets.UTF_8));
                    JsonNode json = objectMapper.readTree(body);
                    System.out.println("Feign ErrorDecoder: raw body = " + body);

                    if (json.has("message")) {
                        message = json.get("message").asText();
                    } else {
                        message = body;
                    }
                }
            } catch (IOException e) {
                message = rawBody.isEmpty() ? "Error reading response body" : rawBody;
            }

            // Log everything for debugging
            System.out.println("Feign ErrorDecoder: method=" + methodKey);
            System.out.println("Status: " + response.status());
            System.out.println("Raw body: " + rawBody);
            System.out.println("Parsed message: " + message);

            return new ResponseStatusException(HttpStatus.valueOf(response.status()), message);
        }
    }
}

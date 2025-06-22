package com.yugo.trip.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI yugoOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Yugo Trip Service")
                        .version("1.0")
                        .contact(new Contact()
                                .name("API Support")
                                .email("support@yugo.com")));
    }
}

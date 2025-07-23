package com.yugo.trip;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.yugo.trip.client")
@EnableScheduling
public class YugoTripApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(YugoTripApplication.class);
        application.addInitializers(new DotEnvInitializer());
        application.run(args);
    }

}

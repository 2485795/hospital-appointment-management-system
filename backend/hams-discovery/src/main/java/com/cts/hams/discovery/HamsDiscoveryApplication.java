package com.cts.hams.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class HamsDiscoveryApplication {
    public static void main(String[] args) {
        SpringApplication.run(HamsDiscoveryApplication.class, args);
    }
}

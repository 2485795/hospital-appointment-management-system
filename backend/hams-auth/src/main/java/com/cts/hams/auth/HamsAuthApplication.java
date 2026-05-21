package com.cts.hams.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class HamsAuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(HamsAuthApplication.class, args);
    }
}

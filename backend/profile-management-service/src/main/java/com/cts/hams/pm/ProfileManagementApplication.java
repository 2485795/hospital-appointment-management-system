package com.cts.hams.pm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@EnableDiscoveryClient
@ComponentScan(basePackages = {
        "com.cts.hams.pm",
        "com.cts.hams.security"
})

public class ProfileManagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProfileManagementApplication.class, args);
    }
}

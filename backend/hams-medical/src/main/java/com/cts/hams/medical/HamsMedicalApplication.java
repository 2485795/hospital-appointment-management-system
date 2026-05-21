package com.cts.hams.medical;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@ComponentScan(basePackages = {"com.cts.hams.medical", "com.cts.hams.security"})
public class HamsMedicalApplication {
    public static void main(String[] args) {
        SpringApplication.run(HamsMedicalApplication.class, args);
    }
}

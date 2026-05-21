package com.cts.hams.dss;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.ComponentScan;

@EnableDiscoveryClient
@SpringBootApplication
@ComponentScan({
        "com.cts.hams.dss",
        "com.cts.hams.security"
})
public class DoctorScheduleServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DoctorScheduleServiceApplication.class, args);
    }
}

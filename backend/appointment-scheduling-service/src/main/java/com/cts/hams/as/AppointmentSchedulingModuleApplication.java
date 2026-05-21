package com.cts.hams.as;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.SpringVersion;

@SpringBootApplication
@EnableFeignClients
@EnableDiscoveryClient
@ComponentScan({
        "com.cts.hams.as",
        "com.cts.hams.security"
})
public class AppointmentSchedulingModuleApplication {

	public static void main(String[] args) {
		SpringApplication.run(AppointmentSchedulingModuleApplication.class, args);
	}
}

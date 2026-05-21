package com.cts.hams.notificationservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("HAMS Notification Service API")
                        .description("Handles all notifications for patients and doctors")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("HAMS Team")
                                .email("support@hams.com")));
    }
}
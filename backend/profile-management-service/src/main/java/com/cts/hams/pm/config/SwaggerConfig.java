package com.cts.hams.pm.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "HAMS — Profile Management API",
        version = "1.0",
        description = "Hospital Appointment Management System — Profile Management Microservice",
        contact = @Contact(
            name = "Narmadha",
            email = "narmadha.l@cognizant.com"
        )
    )
)
@SecurityScheme(
    name = "Bearer Authentication",
    type = SecuritySchemeType.HTTP,
    bearerFormat = "JWT",
    scheme = "bearer",
    description = "Enter JWT token received from Login API"
)
public class SwaggerConfig {
    // Swagger UI: http://localhost:9093/swagger-ui.html
}
package com.cts.hams.as.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    public static final String GATEWAY_HEADER = "X-Internal-Gateway";
    public static final String USER_ID_HEADER = "X-Auth-User-Id";
    public static final String ROLE_HEADER    = "X-Auth-Role";

    @Bean
    public OpenAPI appointmentServiceOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("Appointment Scheduling Microservice API")
                        .description("""
                                REST API for managing hospital appointments, slots and scheduling.

                                **Security**
                                - Requests must be routed via internal gateway
                                - Header-based authentication is enforced

                                **Actuator endpoints available at:** `/actuator`
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("HMS Development Team")
                                .email("hms-dev@cts.com"))
                        .license(new License().name("Apache 2.0"))
                )

                .servers(List.of(
                        new Server()
                                .url("http://localhost:9091")
                                .description("Local Development Server")
                ))

                .components(new Components()
                        .addSecuritySchemes(GATEWAY_HEADER,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name(GATEWAY_HEADER)
                                        .description("Must be: hams-gateway")
                        )
                        .addSecuritySchemes(USER_ID_HEADER,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name(USER_ID_HEADER)
                                        .description("Authenticated User ID")
                        )
                        .addSecuritySchemes(ROLE_HEADER,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name(ROLE_HEADER)
                                        .description("User Role (ADMIN, DOCTOR, PATIENT)")
                        )
                )

                .addSecurityItem(new SecurityRequirement()
                        .addList(GATEWAY_HEADER)
                        .addList(USER_ID_HEADER)
                        .addList(ROLE_HEADER)
                );
    }
}
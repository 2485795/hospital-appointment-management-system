package com.cts.hams.dss.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("HAMS Slot Scheduling API")
                        .version("1.0.0")
                        .description("Slot management APIs for doctors and patients")
                )
                .components(new Components()

                        // ✅ User ID Header
                        .addSecuritySchemes("UserIdHeader",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-Auth-User-Id")
                        )

                        // ✅ Role Header
                        .addSecuritySchemes("RoleHeader",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-Auth-Role")
                        )

                        // ✅ Internal Gateway Header
                        .addSecuritySchemes("GatewayHeader",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-Internal-Gateway")
                        )
                )
                .addSecurityItem(new SecurityRequirement()
                        .addList("UserIdHeader")
                        .addList("RoleHeader")
                        .addList("GatewayHeader")
                );
    }
}
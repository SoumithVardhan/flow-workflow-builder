package com.flow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI flowOpenAPI() {
        final String securitySchemeName = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("Flow Workflow Builder API")
                        .description("Backend API for the Flow Workflow Builder application.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Soumith Vardhan Sunkari")
                                .url("https://github.com/SoumithSV")))
                // Global security requirement: applied to all operations by default. Public endpoints
                // (/api/auth/**, /api/webhooks/**, /swagger-ui/**, /v3/api-docs/**) are excluded from
                // actual enforcement via SecurityConfig's permitAll rules. Swagger UI may still show a
                // padlock icon on those operations (unless overridden per-operation) — this can be
                // safely ignored since real authentication/authorization enforcement happens in
                // SecurityConfig, not here.
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}

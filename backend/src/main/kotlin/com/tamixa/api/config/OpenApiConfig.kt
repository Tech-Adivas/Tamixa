package com.tamixa.api.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

    @Bean
    fun openAPI(): OpenAPI {
        val securitySchemeName = "bearerAuth"
        // No `servers` entry: every path already starts with /api/v1, so a "/api/v1" server made Swagger's
        // "Try it out" call /api/v1/api/v1/... . Springdoc now uses the host the docs were loaded from.
        return OpenAPI()
            .info(
                Info()
                    .title("Tamixa API")
                    .version("v1")
                    .description("One backend for the Android, iOS, Web and Admin apps. Use the groups (top right) to see the APIs for each app."),
            )
            .addSecurityItem(SecurityRequirement().addList(securitySchemeName))
            .components(
                Components()
                    .addSecuritySchemes(
                        securitySchemeName,
                        SecurityScheme()
                            .name(securitySchemeName)
                            .type(SecurityScheme.Type.HTTP)
                            .scheme("bearer")
                            .bearerFormat("JWT")
                    )
            )
    }
}

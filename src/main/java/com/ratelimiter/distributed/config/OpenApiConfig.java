package com.ratelimiter.distributed.config;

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
    public OpenAPI distributedRateLimiterOpenApi() {
        final String apiKeyScheme = "ApiKeyAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("Distributed Rate Limiter API")
                        .description("Secure distributed rate limiter with admin-managed policies")
                        .version("v1"))
                .addSecurityItem(new SecurityRequirement().addList(apiKeyScheme))
                .components(new Components().addSecuritySchemes(apiKeyScheme,
                        new SecurityScheme()
                                .name("X-API-KEY")
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)));
    }
}


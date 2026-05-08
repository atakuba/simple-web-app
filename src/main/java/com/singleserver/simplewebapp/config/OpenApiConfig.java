package com.singleserver.simplewebapp.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI SimpleWebbAppOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Backend API for Chicago Building Compliance")
                        .version("1.0.0")
                        .description("API for querying Chicago building violations, scofflaw properties, and comments."));
    }
}
package com.shreyabhat.ai_spring_microservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI aiSpringMicroserviceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI-Powered Spring Boot Microservice")
                        .description("REST API that proxies prompts to an LLM, persists query history, and logs requests to Kafka")
                        .version("v1"));
    }
}

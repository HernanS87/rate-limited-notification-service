package com.modak.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for OpenAPI/Swagger documentation.
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI notificationServiceAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Rate Limited Notification Service API")
                        .description("""
                                REST API for sending rate-limited notifications.
                                
                                **Rate Limit Rules:**
                                - `news`: 1 notification per day
                                - `status`: 2 notifications per minute
                                - `marketing`: 3 notifications per hour
                                
                                Requests exceeding these limits will return HTTP 429.
                                """)
                        .version("1.0.0"));
    }
}
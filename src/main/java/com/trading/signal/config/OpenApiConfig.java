package com.trading.signal.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Trading Signal Tracker API")
                        .description("Backend API for tracking crypto trading signals with live Binance price integration")
                        .version("1.0.0"));
    }
}

package com.trading.signal.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Value("${binance.api.base-url}")
    private String binanceBaseUrl;

    @Bean
    public RestClient binanceRestClient() {
        return RestClient.builder()
                .baseUrl(binanceBaseUrl)
                .build();
    }
}

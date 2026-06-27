package com.trading.signal.service;

import com.trading.signal.exception.BinanceApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class BinanceService {

    private final RestClient binanceRestClient;

    public BigDecimal getCurrentPrice(String symbol) {
        try {
            log.debug("Fetching price for symbol: {}", symbol);

            @SuppressWarnings("unchecked")
            Map<String, String> response = binanceRestClient.get()
                    .uri("/api/v3/ticker/price?symbol={symbol}", symbol.toUpperCase())
                    .retrieve()
                    .body(Map.class);

            if (response == null || !response.containsKey("price")) {
                throw new BinanceApiException("Invalid response from Binance for symbol: " + symbol);
            }

            BigDecimal price = new BigDecimal(response.get("price"));
            log.debug("Current price for {}: {}", symbol, price);
            return price;

        } catch (RestClientException ex) {
            log.error("Failed to fetch price for symbol {} from Binance", symbol, ex);
            throw new BinanceApiException(symbol, ex);
        }
    }
}

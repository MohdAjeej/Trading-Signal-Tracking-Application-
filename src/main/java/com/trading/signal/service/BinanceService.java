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
        var upperSymbol = symbol.toUpperCase();
        log.debug("Fetching live price for {}", upperSymbol);

        try {
            @SuppressWarnings("unchecked")
            var response = (Map<String, String>) binanceRestClient.get()
                    .uri("/api/v3/ticker/price?symbol={symbol}", upperSymbol)
                    .retrieve()
                    .body(Map.class);

            return parsePrice(response, upperSymbol);

        } catch (RestClientException ex) {
            log.error("Binance API call failed for symbol {}: {}", upperSymbol, ex.getMessage());
            throw new BinanceApiException(upperSymbol, ex);
        }
    }

    private BigDecimal parsePrice(Map<String, String> response, String symbol) {
        if (response == null || !response.containsKey("price")) {
            throw new BinanceApiException("Invalid response from Binance for " + symbol);
        }
        var price = new BigDecimal(response.get("price"));
        log.debug("{} current price: {}", symbol, price);
        return price;
    }
}

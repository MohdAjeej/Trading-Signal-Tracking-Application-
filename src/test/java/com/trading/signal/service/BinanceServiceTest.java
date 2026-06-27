package com.trading.signal.service;

import com.trading.signal.exception.BinanceApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BinanceServiceTest {

    @Mock
    private RestClient binanceRestClient;

    @Mock
    private RestClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec requestHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private BinanceService binanceService;

    @BeforeEach
    void setUp() {
        binanceService = new BinanceService(binanceRestClient);
        when(binanceRestClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(any(String.class), any(Object.class))).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
    }

    @Test
    void getCurrentPrice_returnsPrice_forValidSymbol() {
        when(responseSpec.body(Map.class)).thenReturn(Map.of("symbol", "BTCUSDT", "price", "65000.50"));

        BigDecimal price = binanceService.getCurrentPrice("BTCUSDT");

        assertThat(price).isEqualByComparingTo(new BigDecimal("65000.50"));
    }

    @Test
    void getCurrentPrice_uppercasesSymbol() {
        when(responseSpec.body(Map.class)).thenReturn(Map.of("price", "2000.00"));

        binanceService.getCurrentPrice("ethusdt");

        verify(requestHeadersUriSpec).uri(any(String.class), eq("ETHUSDT"));
    }

    @Test
    void getCurrentPrice_throwsBinanceApiException_onNullResponse() {
        when(responseSpec.body(Map.class)).thenReturn(null);

        assertThatThrownBy(() -> binanceService.getCurrentPrice("BTCUSDT"))
                .isInstanceOf(BinanceApiException.class)
                .hasMessageContaining("Invalid response");
    }

    @Test
    void getCurrentPrice_throwsBinanceApiException_whenPriceKeyMissing() {
        when(responseSpec.body(Map.class)).thenReturn(Map.of("symbol", "BTCUSDT"));

        assertThatThrownBy(() -> binanceService.getCurrentPrice("BTCUSDT"))
                .isInstanceOf(BinanceApiException.class)
                .hasMessageContaining("Invalid response");
    }

    @Test
    void getCurrentPrice_throwsBinanceApiException_onNetworkError() {
        when(responseSpec.body(Map.class)).thenThrow(new RestClientException("Connection refused"));

        assertThatThrownBy(() -> binanceService.getCurrentPrice("BTCUSDT"))
                .isInstanceOf(BinanceApiException.class)
                .hasMessageContaining("BTCUSDT");
    }
}

package com.trading.signal.exception;

public class BinanceApiException extends RuntimeException {

    public BinanceApiException(String symbol, Throwable cause) {
        super("Failed to fetch price for symbol: " + symbol, cause);
    }

    public BinanceApiException(String message) {
        super(message);
    }
}

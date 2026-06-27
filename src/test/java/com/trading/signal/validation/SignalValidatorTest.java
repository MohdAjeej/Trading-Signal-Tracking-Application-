package com.trading.signal.validation;

import com.trading.signal.dto.SignalCreateRequest;
import com.trading.signal.enums.Direction;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SignalValidatorTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    // ---- BUY Validation ----

    @Test
    void buySignal_valid_withCorrectPriceLevels() {
        SignalCreateRequest request = validBuyRequest();
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void buySignal_invalid_whenStopLossAboveEntry() {
        SignalCreateRequest request = validBuyRequest();
        request.setStopLoss(BigDecimal.valueOf(105)); // SL > entry (100)
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().contains("stop loss must be less than entry price"));
    }

    @Test
    void buySignal_invalid_whenStopLossEqualsEntry() {
        SignalCreateRequest request = validBuyRequest();
        request.setStopLoss(BigDecimal.valueOf(100));
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("stop loss must be less than entry price"));
    }

    @Test
    void buySignal_invalid_whenTargetBelowEntry() {
        SignalCreateRequest request = validBuyRequest();
        request.setTargetPrice(BigDecimal.valueOf(95)); // TP < entry (100)
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("target price must be greater than entry price"));
    }

    @Test
    void buySignal_invalid_whenTargetEqualsEntry() {
        SignalCreateRequest request = validBuyRequest();
        request.setTargetPrice(BigDecimal.valueOf(100));
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("target price must be greater than entry price"));
    }

    // ---- SELL Validation ----

    @Test
    void sellSignal_valid_withCorrectPriceLevels() {
        SignalCreateRequest request = validSellRequest();
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void sellSignal_invalid_whenStopLossBelowEntry() {
        SignalCreateRequest request = validSellRequest();
        request.setStopLoss(BigDecimal.valueOf(95)); // SL < entry (100)
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("stop loss must be greater than entry price"));
    }

    @Test
    void sellSignal_invalid_whenTargetAboveEntry() {
        SignalCreateRequest request = validSellRequest();
        request.setTargetPrice(BigDecimal.valueOf(110)); // TP > entry (100)
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("target price must be less than entry price"));
    }

    // ---- Time Validation ----

    @Test
    void request_invalid_whenEntryTimeMoreThan24HoursAgo() {
        SignalCreateRequest request = validBuyRequest();
        request.setEntryTime(LocalDateTime.now().minusHours(25));
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("24 hours"));
    }

    @Test
    void request_valid_whenEntryTimeExactly24HoursAgo() {
        SignalCreateRequest request = validBuyRequest();
        // Just within the 24h window
        request.setEntryTime(LocalDateTime.now().minusHours(23).minusMinutes(59));
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void request_invalid_whenExpiryBeforeEntry() {
        SignalCreateRequest request = validBuyRequest();
        request.setExpiryTime(request.getEntryTime().minusHours(1));
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Expiry time must be after entry time"));
    }

    @Test
    void request_invalid_whenExpiryEqualsEntry() {
        SignalCreateRequest request = validBuyRequest();
        request.setExpiryTime(request.getEntryTime());
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Expiry time must be after entry time"));
    }

    @Test
    void request_invalid_whenSymbolIsBlank() {
        SignalCreateRequest request = validBuyRequest();
        request.setSymbol("");
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Symbol is required"));
    }

    @Test
    void request_invalid_whenDirectionIsNull() {
        SignalCreateRequest request = validBuyRequest();
        request.setDirection(null);
        Set<ConstraintViolation<SignalCreateRequest>> violations = validator.validate(request);
        assertThat(violations).anyMatch(v -> v.getMessage().contains("Direction is required"));
    }

    // ---- Helpers ----

    private SignalCreateRequest validBuyRequest() {
        SignalCreateRequest req = new SignalCreateRequest();
        req.setSymbol("BTCUSDT");
        req.setDirection(Direction.BUY);
        req.setEntryPrice(BigDecimal.valueOf(100));
        req.setStopLoss(BigDecimal.valueOf(90));
        req.setTargetPrice(BigDecimal.valueOf(120));
        req.setEntryTime(LocalDateTime.now().minusMinutes(10));
        req.setExpiryTime(LocalDateTime.now().plusHours(24));
        return req;
    }

    private SignalCreateRequest validSellRequest() {
        SignalCreateRequest req = new SignalCreateRequest();
        req.setSymbol("ETHUSDT");
        req.setDirection(Direction.SELL);
        req.setEntryPrice(BigDecimal.valueOf(100));
        req.setStopLoss(BigDecimal.valueOf(110));
        req.setTargetPrice(BigDecimal.valueOf(80));
        req.setEntryTime(LocalDateTime.now().minusMinutes(10));
        req.setExpiryTime(LocalDateTime.now().plusHours(24));
        return req;
    }
}

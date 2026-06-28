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
        assertThat(validator.validate(validBuyRequest())).isEmpty();
    }

    @Test
    void buySignal_invalid_whenStopLossAboveEntry() {
        var req = validBuyRequest();
        req.setStopLoss(BigDecimal.valueOf(105));
        assertHasViolation(validator.validate(req), "stop loss must be below entry price");
    }

    @Test
    void buySignal_invalid_whenStopLossEqualsEntry() {
        var req = validBuyRequest();
        req.setStopLoss(BigDecimal.valueOf(100));
        assertHasViolation(validator.validate(req), "stop loss must be below entry price");
    }

    @Test
    void buySignal_invalid_whenTargetBelowEntry() {
        var req = validBuyRequest();
        req.setTargetPrice(BigDecimal.valueOf(95));
        assertHasViolation(validator.validate(req), "target price must be above entry price");
    }

    @Test
    void buySignal_invalid_whenTargetEqualsEntry() {
        var req = validBuyRequest();
        req.setTargetPrice(BigDecimal.valueOf(100));
        assertHasViolation(validator.validate(req), "target price must be above entry price");
    }

    // ---- SELL Validation ----

    @Test
    void sellSignal_valid_withCorrectPriceLevels() {
        assertThat(validator.validate(validSellRequest())).isEmpty();
    }

    @Test
    void sellSignal_invalid_whenStopLossBelowEntry() {
        var req = validSellRequest();
        req.setStopLoss(BigDecimal.valueOf(95));
        assertHasViolation(validator.validate(req), "stop loss must be above entry price");
    }

    @Test
    void sellSignal_invalid_whenTargetAboveEntry() {
        var req = validSellRequest();
        req.setTargetPrice(BigDecimal.valueOf(110));
        assertHasViolation(validator.validate(req), "target price must be below entry price");
    }

    // ---- Time Validation ----

    @Test
    void request_invalid_whenEntryTimeMoreThan24HoursAgo() {
        var req = validBuyRequest();
        req.setEntryTime(LocalDateTime.now().minusHours(25));
        assertHasViolation(validator.validate(req), "more than 24 hours in the past");
    }

    @Test
    void request_valid_whenEntryTimeJustWithin24Hours() {
        var req = validBuyRequest();
        req.setEntryTime(LocalDateTime.now().minusHours(23).minusMinutes(59));
        assertThat(validator.validate(req)).isEmpty();
    }

    @Test
    void request_invalid_whenExpiryBeforeEntry() {
        var req = validBuyRequest();
        req.setExpiryTime(req.getEntryTime().minusHours(1));
        assertHasViolation(validator.validate(req), "Expiry time must be after entry time");
    }

    @Test
    void request_invalid_whenExpiryEqualsEntry() {
        var req = validBuyRequest();
        req.setExpiryTime(req.getEntryTime());
        assertHasViolation(validator.validate(req), "Expiry time must be after entry time");
    }

    @Test
    void request_invalid_whenSymbolIsBlank() {
        var req = validBuyRequest();
        req.setSymbol("");
        assertHasViolation(validator.validate(req), "Symbol is required");
    }

    @Test
    void request_invalid_whenDirectionIsNull() {
        var req = validBuyRequest();
        req.setDirection(null);
        assertHasViolation(validator.validate(req), "Direction is required");
    }

    // ---- helpers ----

    private void assertHasViolation(Set<ConstraintViolation<SignalCreateRequest>> violations, String fragment) {
        assertThat(violations).isNotEmpty();
        assertThat(violations).anyMatch(v -> v.getMessage().contains(fragment));
    }

    private SignalCreateRequest validBuyRequest() {
        var req = new SignalCreateRequest();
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
        var req = new SignalCreateRequest();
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

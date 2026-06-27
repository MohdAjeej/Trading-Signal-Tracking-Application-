package com.trading.signal.service;

import com.trading.signal.entity.Signal;
import com.trading.signal.enums.Direction;
import com.trading.signal.enums.SignalStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SignalEvaluationServiceTest {

    private SignalEvaluationService evaluationService;

    @BeforeEach
    void setUp() {
        evaluationService = new SignalEvaluationService();
    }

    // ---- BUY Status Logic ----

    @Test
    void buySignal_targetHit_whenPriceReachesTarget() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(120))).isEqualTo(SignalStatus.TARGET_HIT);
    }

    @Test
    void buySignal_targetHit_whenPriceExceedsTarget() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(130))).isEqualTo(SignalStatus.TARGET_HIT);
    }

    @Test
    void buySignal_stopLossHit_whenPriceReachesStopLoss() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(90))).isEqualTo(SignalStatus.STOPLOSS_HIT);
    }

    @Test
    void buySignal_stopLossHit_whenPriceBelowStopLoss() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(80))).isEqualTo(SignalStatus.STOPLOSS_HIT);
    }

    @Test
    void buySignal_remainsOpen_whenPriceBetweenLevels() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(105))).isEqualTo(SignalStatus.OPEN);
    }

    // ---- SELL Status Logic ----

    @Test
    void sellSignal_targetHit_whenPriceReachesTarget() {
        Signal signal = sellSignal(BigDecimal.valueOf(100), BigDecimal.valueOf(110), BigDecimal.valueOf(80));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(80))).isEqualTo(SignalStatus.TARGET_HIT);
    }

    @Test
    void sellSignal_targetHit_whenPriceBelowTarget() {
        Signal signal = sellSignal(BigDecimal.valueOf(100), BigDecimal.valueOf(110), BigDecimal.valueOf(80));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(70))).isEqualTo(SignalStatus.TARGET_HIT);
    }

    @Test
    void sellSignal_stopLossHit_whenPriceReachesStopLoss() {
        Signal signal = sellSignal(BigDecimal.valueOf(100), BigDecimal.valueOf(110), BigDecimal.valueOf(80));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(110))).isEqualTo(SignalStatus.STOPLOSS_HIT);
    }

    @Test
    void sellSignal_stopLossHit_whenPriceAboveStopLoss() {
        Signal signal = sellSignal(BigDecimal.valueOf(100), BigDecimal.valueOf(110), BigDecimal.valueOf(80));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(120))).isEqualTo(SignalStatus.STOPLOSS_HIT);
    }

    @Test
    void sellSignal_remainsOpen_whenPriceBetweenLevels() {
        Signal signal = sellSignal(BigDecimal.valueOf(100), BigDecimal.valueOf(110), BigDecimal.valueOf(80));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(95))).isEqualTo(SignalStatus.OPEN);
    }

    // ---- Expiry Logic ----

    @Test
    void signal_expired_whenPastExpiryAndNoLevelHit() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        signal.setExpiryTime(LocalDateTime.now().minusMinutes(1));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(105))).isEqualTo(SignalStatus.EXPIRED);
    }

    @Test
    void signal_notExpired_whenBeforeExpiry() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        signal.setExpiryTime(LocalDateTime.now().plusHours(1));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(105))).isEqualTo(SignalStatus.OPEN);
    }

    @Test
    void finalStatus_neverChanges_targetHit() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        signal.setStatus(SignalStatus.TARGET_HIT);
        // Even if price drops below stop loss, status stays TARGET_HIT
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(80))).isEqualTo(SignalStatus.TARGET_HIT);
    }

    @Test
    void finalStatus_neverChanges_stopLossHit() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        signal.setStatus(SignalStatus.STOPLOSS_HIT);
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(150))).isEqualTo(SignalStatus.STOPLOSS_HIT);
    }

    @Test
    void finalStatus_neverChanges_expired() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        signal.setStatus(SignalStatus.EXPIRED);
        signal.setExpiryTime(LocalDateTime.now().minusDays(1));
        assertThat(evaluationService.evaluateStatus(signal, BigDecimal.valueOf(150))).isEqualTo(SignalStatus.EXPIRED);
    }

    // ---- ROI Calculation ----

    @Test
    void buyRoi_positive_whenPriceAboveEntry() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        BigDecimal roi = evaluationService.calculateRoi(signal, BigDecimal.valueOf(110));
        assertThat(roi).isEqualByComparingTo(BigDecimal.valueOf(10.00));
    }

    @Test
    void buyRoi_negative_whenPriceBelowEntry() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        BigDecimal roi = evaluationService.calculateRoi(signal, BigDecimal.valueOf(95));
        assertThat(roi).isEqualByComparingTo(BigDecimal.valueOf(-5.00));
    }

    @Test
    void sellRoi_positive_whenPriceBelowEntry() {
        Signal signal = sellSignal(BigDecimal.valueOf(100), BigDecimal.valueOf(110), BigDecimal.valueOf(80));
        BigDecimal roi = evaluationService.calculateRoi(signal, BigDecimal.valueOf(90));
        assertThat(roi).isEqualByComparingTo(BigDecimal.valueOf(10.00));
    }

    @Test
    void sellRoi_negative_whenPriceAboveEntry() {
        Signal signal = sellSignal(BigDecimal.valueOf(100), BigDecimal.valueOf(110), BigDecimal.valueOf(80));
        BigDecimal roi = evaluationService.calculateRoi(signal, BigDecimal.valueOf(105));
        assertThat(roi).isEqualByComparingTo(BigDecimal.valueOf(-5.00));
    }

    @Test
    void roi_hasTwoDecimalPrecision() {
        Signal signal = buySignal(BigDecimal.valueOf(100), BigDecimal.valueOf(90), BigDecimal.valueOf(120));
        BigDecimal roi = evaluationService.calculateRoi(signal, BigDecimal.valueOf(103.333));
        assertThat(roi.scale()).isEqualTo(2);
    }

    // ---- Helpers ----

    private Signal buySignal(BigDecimal entry, BigDecimal sl, BigDecimal tp) {
        return Signal.builder()
                .direction(Direction.BUY)
                .entryPrice(entry)
                .stopLoss(sl)
                .targetPrice(tp)
                .status(SignalStatus.OPEN)
                .entryTime(LocalDateTime.now().minusHours(1))
                .expiryTime(LocalDateTime.now().plusHours(24))
                .build();
    }

    private Signal sellSignal(BigDecimal entry, BigDecimal sl, BigDecimal tp) {
        return Signal.builder()
                .direction(Direction.SELL)
                .entryPrice(entry)
                .stopLoss(sl)
                .targetPrice(tp)
                .status(SignalStatus.OPEN)
                .entryTime(LocalDateTime.now().minusHours(1))
                .expiryTime(LocalDateTime.now().plusHours(24))
                .build();
    }
}

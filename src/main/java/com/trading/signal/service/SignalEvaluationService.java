package com.trading.signal.service;

import com.trading.signal.entity.Signal;
import com.trading.signal.enums.Direction;
import com.trading.signal.enums.SignalStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@Slf4j
public class SignalEvaluationService {

    public SignalStatus evaluateStatus(Signal signal, BigDecimal currentPrice) {
        // Final states never change
        if (signal.getStatus() == SignalStatus.TARGET_HIT
                || signal.getStatus() == SignalStatus.STOPLOSS_HIT
                || signal.getStatus() == SignalStatus.EXPIRED) {
            return signal.getStatus();
        }

        if (signal.getDirection() == Direction.BUY) {
            if (currentPrice.compareTo(signal.getTargetPrice()) >= 0) {
                return SignalStatus.TARGET_HIT;
            }
            if (currentPrice.compareTo(signal.getStopLoss()) <= 0) {
                return SignalStatus.STOPLOSS_HIT;
            }
        } else {
            if (currentPrice.compareTo(signal.getTargetPrice()) <= 0) {
                return SignalStatus.TARGET_HIT;
            }
            if (currentPrice.compareTo(signal.getStopLoss()) >= 0) {
                return SignalStatus.STOPLOSS_HIT;
            }
        }

        if (LocalDateTime.now().isAfter(signal.getExpiryTime())) {
            return SignalStatus.EXPIRED;
        }

        return SignalStatus.OPEN;
    }

    public BigDecimal calculateRoi(Signal signal, BigDecimal currentPrice) {
        BigDecimal roi;
        if (signal.getDirection() == Direction.BUY) {
            roi = currentPrice.subtract(signal.getEntryPrice())
                    .divide(signal.getEntryPrice(), 10, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        } else {
            roi = signal.getEntryPrice().subtract(currentPrice)
                    .divide(signal.getEntryPrice(), 10, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }
        return roi.setScale(2, RoundingMode.HALF_UP);
    }
}

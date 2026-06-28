package com.trading.signal.service;

import com.trading.signal.entity.Signal;
import com.trading.signal.enums.Direction;
import com.trading.signal.enums.SignalStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import static com.trading.signal.enums.SignalStatus.*;

@Service
public class SignalEvaluationService {

    public SignalStatus evaluateStatus(Signal signal, BigDecimal currentPrice) {
        // Terminal states are permanent — never re-evaluate
        if (isTerminal(signal.getStatus())) {
            return signal.getStatus();
        }

        return signal.getDirection() == Direction.BUY
                ? evaluateBuy(signal, currentPrice)
                : evaluateSell(signal, currentPrice);
    }

    private SignalStatus evaluateBuy(Signal signal, BigDecimal price) {
        if (price.compareTo(signal.getTargetPrice()) >= 0) return TARGET_HIT;
        if (price.compareTo(signal.getStopLoss())    <= 0) return STOPLOSS_HIT;
        if (isExpired(signal))                             return EXPIRED;
        return OPEN;
    }

    private SignalStatus evaluateSell(Signal signal, BigDecimal price) {
        if (price.compareTo(signal.getTargetPrice()) <= 0) return TARGET_HIT;
        if (price.compareTo(signal.getStopLoss())    >= 0) return STOPLOSS_HIT;
        if (isExpired(signal))                             return EXPIRED;
        return OPEN;
    }

    public BigDecimal calculateRoi(Signal signal, BigDecimal currentPrice) {
        // BUY profits when price rises; SELL profits when price falls
        BigDecimal priceDiff = signal.getDirection() == Direction.BUY
                ? currentPrice.subtract(signal.getEntryPrice())
                : signal.getEntryPrice().subtract(currentPrice);

        return priceDiff
                .divide(signal.getEntryPrice(), 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isTerminal(SignalStatus status) {
        return status == TARGET_HIT || status == STOPLOSS_HIT || status == EXPIRED;
    }

    private boolean isExpired(Signal signal) {
        return LocalDateTime.now().isAfter(signal.getExpiryTime());
    }
}

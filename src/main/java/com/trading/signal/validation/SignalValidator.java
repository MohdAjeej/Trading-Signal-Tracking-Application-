package com.trading.signal.validation;

import com.trading.signal.dto.SignalCreateRequest;
import com.trading.signal.enums.Direction;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class SignalValidator implements ConstraintValidator<ValidSignal, SignalCreateRequest> {

    @Override
    public boolean isValid(SignalCreateRequest req, ConstraintValidatorContext ctx) {
        if (req == null) return true;

        // Skip cross-field checks when basic fields are missing — @NotNull handles those
        if (hasNullFields(req)) return true;

        ctx.disableDefaultConstraintViolation();
        boolean valid = true;

        if (req.getDirection() == Direction.BUY) {
            valid &= check(req.getStopLoss().compareTo(req.getEntryPrice()) < 0,
                    "BUY signal: stop loss must be below entry price", ctx);
            valid &= check(req.getTargetPrice().compareTo(req.getEntryPrice()) > 0,
                    "BUY signal: target price must be above entry price", ctx);

        } else if (req.getDirection() == Direction.SELL) {
            valid &= check(req.getStopLoss().compareTo(req.getEntryPrice()) > 0,
                    "SELL signal: stop loss must be above entry price", ctx);
            valid &= check(req.getTargetPrice().compareTo(req.getEntryPrice()) < 0,
                    "SELL signal: target price must be below entry price", ctx);
        }

        var earliest = LocalDateTime.now().minusHours(24);
        valid &= check(!req.getEntryTime().isBefore(earliest),
                "Entry time cannot be more than 24 hours in the past", ctx);

        valid &= check(req.getExpiryTime().isAfter(req.getEntryTime()),
                "Expiry time must be after entry time", ctx);

        return valid;
    }

    private boolean hasNullFields(SignalCreateRequest req) {
        return req.getDirection() == null
                || req.getEntryPrice() == null
                || req.getStopLoss()   == null
                || req.getTargetPrice() == null
                || req.getEntryTime()  == null
                || req.getExpiryTime() == null;
    }

    // Adds a violation message and returns false when the condition fails
    private boolean check(boolean condition, String message, ConstraintValidatorContext ctx) {
        if (!condition) {
            ctx.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        }
        return condition;
    }
}

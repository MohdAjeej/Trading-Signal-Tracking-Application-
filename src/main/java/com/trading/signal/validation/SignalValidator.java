package com.trading.signal.validation;

import com.trading.signal.dto.SignalCreateRequest;
import com.trading.signal.enums.Direction;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

public class SignalValidator implements ConstraintValidator<ValidSignal, SignalCreateRequest> {

    @Override
    public boolean isValid(SignalCreateRequest request, ConstraintValidatorContext context) {
        if (request == null) return true;

        // Skip if fields are null — @NotNull handles those
        if (request.getDirection() == null || request.getEntryPrice() == null
                || request.getStopLoss() == null || request.getTargetPrice() == null
                || request.getEntryTime() == null || request.getExpiryTime() == null) {
            return true;
        }

        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (request.getDirection() == Direction.BUY) {
            if (request.getStopLoss().compareTo(request.getEntryPrice()) >= 0) {
                context.buildConstraintViolationWithTemplate(
                        "BUY signal: stop loss must be less than entry price")
                        .addConstraintViolation();
                valid = false;
            }
            if (request.getTargetPrice().compareTo(request.getEntryPrice()) <= 0) {
                context.buildConstraintViolationWithTemplate(
                        "BUY signal: target price must be greater than entry price")
                        .addConstraintViolation();
                valid = false;
            }
        } else if (request.getDirection() == Direction.SELL) {
            if (request.getStopLoss().compareTo(request.getEntryPrice()) <= 0) {
                context.buildConstraintViolationWithTemplate(
                        "SELL signal: stop loss must be greater than entry price")
                        .addConstraintViolation();
                valid = false;
            }
            if (request.getTargetPrice().compareTo(request.getEntryPrice()) >= 0) {
                context.buildConstraintViolationWithTemplate(
                        "SELL signal: target price must be less than entry price")
                        .addConstraintViolation();
                valid = false;
            }
        }

        LocalDateTime now = LocalDateTime.now();

        if (request.getEntryTime().isBefore(now.minusHours(24))) {
            context.buildConstraintViolationWithTemplate(
                    "Entry time cannot be more than 24 hours in the past")
                    .addConstraintViolation();
            valid = false;
        }

        if (!request.getExpiryTime().isAfter(request.getEntryTime())) {
            context.buildConstraintViolationWithTemplate(
                    "Expiry time must be after entry time")
                    .addConstraintViolation();
            valid = false;
        }

        return valid;
    }
}

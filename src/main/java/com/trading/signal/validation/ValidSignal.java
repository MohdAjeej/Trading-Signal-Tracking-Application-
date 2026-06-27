package com.trading.signal.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = SignalValidator.class)
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSignal {
    String message() default "Invalid signal configuration";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

package com.caresync.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Duration;

public class TimeRangeValidator implements ConstraintValidator<ValidTimeRange, TimeRangeAware> {

    @Override
    public boolean isValid(TimeRangeAware value, ConstraintValidatorContext context) {
        if (value == null || value.startTime() == null || value.endTime() == null) {
            return true; // @NotNull on the fields reports missing values
        }
        if (!value.endTime().isAfter(value.startTime())) {
            return reject(context, "must be after the start time");
        }
        if (value.slotDurationMinutes() == null) {
            return true;
        }
        long minutes = Duration.between(value.startTime(), value.endTime()).toMinutes();
        if (minutes < value.slotDurationMinutes()) {
            return reject(context, "must leave room for at least one " + value.slotDurationMinutes() + "-minute slot");
        }
        return true;
    }

    /** Reports the problem on the "endTime" field so the form can show it under that input. */
    private boolean reject(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode("endTime")
                .addConstraintViolation();
        return false;
    }
}

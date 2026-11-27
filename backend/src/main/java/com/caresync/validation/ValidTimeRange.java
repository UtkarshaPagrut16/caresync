package com.caresync.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Custom class-level constraint: the object's end time must be after its start time,
 * and the gap must fit at least one slot. Applied to availability requests.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TimeRangeValidator.class)
public @interface ValidTimeRange {

    String message() default "End time must be after start time and leave room for at least one slot";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

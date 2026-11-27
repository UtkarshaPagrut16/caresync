package com.caresync.dto;

import com.caresync.validation.ValidationPatterns;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DoctorRequest(
        @NotBlank(message = "is required")
        @Pattern(regexp = ValidationPatterns.PERSON_NAME, message = ValidationPatterns.PERSON_NAME_MESSAGE)
        String fullName,

        @NotBlank(message = "is required") @Size(max = 60, message = "must be at most 60 characters")
        String specialization,

        @NotBlank(message = "is required") @Size(max = 120, message = "must be at most 120 characters")
        String qualification,

        @NotBlank(message = "is required")
        @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE)
        String phone,

        @NotBlank(message = "is required") @Email(message = "must be a valid email address")
        @Size(max = 120, message = "must be at most 120 characters")
        String email,

        @NotNull(message = "is required")
        @DecimalMin(value = "0.0", message = "cannot be negative")
        @DecimalMax(value = "100000.0", message = "must be at most 100000")
        @Digits(integer = 6, fraction = 2, message = "must have at most 2 decimal places")
        BigDecimal consultationFee,

        @NotNull(message = "is required") @Min(value = 0, message = "cannot be negative")
        @Max(value = 60, message = "must be at most 60 years")
        Integer experienceYears,

        Boolean active) {
}

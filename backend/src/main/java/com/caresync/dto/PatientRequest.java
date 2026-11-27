package com.caresync.dto;

import com.caresync.entity.Gender;
import com.caresync.validation.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientRequest(
        @NotBlank(message = "is required")
        @Pattern(regexp = ValidationPatterns.PERSON_NAME, message = ValidationPatterns.PERSON_NAME_MESSAGE)
        String fullName,

        @NotNull(message = "is required") @Past(message = "must be a date in the past")
        LocalDate dateOfBirth,

        @NotNull(message = "is required") Gender gender,

        @NotBlank(message = "is required")
        @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE)
        String phone,

        @Email(message = "must be a valid email address") @Size(max = 120, message = "must be at most 120 characters")
        String email,

        @Size(max = 255, message = "must be at most 255 characters")
        String address,

        @Pattern(regexp = ValidationPatterns.BLOOD_GROUP, message = ValidationPatterns.BLOOD_GROUP_MESSAGE)
        String bloodGroup) {
}

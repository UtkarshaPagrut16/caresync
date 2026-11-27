package com.caresync.dto;

import com.caresync.entity.Role;
import com.caresync.validation.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Self-registration. Only RECEPTIONIST or DOCTOR may be requested; the account stays
 * inactive until an administrator approves it in User Management.
 */
public record RegisterRequest(
        @NotBlank(message = "is required")
        @Pattern(regexp = ValidationPatterns.PERSON_NAME, message = ValidationPatterns.PERSON_NAME_MESSAGE)
        String fullName,

        @NotBlank(message = "is required") @Email(message = "must be a valid email address")
        @Size(max = 120, message = "must be at most 120 characters")
        String email,

        @NotBlank(message = "is required")
        @Pattern(regexp = ValidationPatterns.PASSWORD, message = ValidationPatterns.PASSWORD_MESSAGE)
        String password,

        @NotNull(message = "is required") Role role) {
}

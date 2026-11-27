package com.caresync.dto;

import com.caresync.entity.Role;
import com.caresync.validation.ValidationPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Admin edits an account: name, role, doctor link and active flag (approve / disable). */
public record UpdateUserRequest(
        @NotBlank(message = "is required")
        @Pattern(regexp = ValidationPatterns.PERSON_NAME, message = ValidationPatterns.PERSON_NAME_MESSAGE)
        String fullName,

        @NotNull(message = "is required") Role role,

        Long doctorId,

        @NotNull(message = "is required") Boolean active) {
}

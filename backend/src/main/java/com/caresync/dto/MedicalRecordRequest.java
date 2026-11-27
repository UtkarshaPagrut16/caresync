package com.caresync.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Create a record for an appointment. Patient, doctor and visit date come from the appointment. */
public record MedicalRecordRequest(
        @NotNull(message = "is required") Long appointmentId,
        @NotBlank(message = "is required") @Size(max = 2000, message = "must be at most 2000 characters") String symptoms,
        @NotBlank(message = "is required") @Size(max = 500, message = "must be at most 500 characters") String diagnosis,
        @Size(max = 2000, message = "must be at most 2000 characters") String prescription,
        @Size(max = 2000, message = "must be at most 2000 characters") String doctorNotes) {
}

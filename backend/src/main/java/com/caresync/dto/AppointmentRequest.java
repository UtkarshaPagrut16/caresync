package com.caresync.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/** Used for booking (POST) and rescheduling (PUT). The end time is calculated from availability. */
public record AppointmentRequest(
        @NotNull(message = "is required") Long patientId,
        @NotNull(message = "is required") Long doctorId,
        @NotNull(message = "is required") LocalDate appointmentDate,
        @NotNull(message = "is required") LocalTime startTime,
        @Size(max = 255, message = "must be at most 255 characters") String reason) {
}

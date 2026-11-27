package com.caresync.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record MedicalRecordResponse(
        Long id,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        String specialization,
        Long appointmentId,
        LocalTime appointmentTime,
        LocalDate visitDate,
        String symptoms,
        String diagnosis,
        String prescription,
        String doctorNotes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}

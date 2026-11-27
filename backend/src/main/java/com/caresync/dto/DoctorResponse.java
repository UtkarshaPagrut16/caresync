package com.caresync.dto;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.List;

public record DoctorResponse(
        Long id,
        String fullName,
        String specialization,
        String qualification,
        String phone,
        String email,
        BigDecimal consultationFee,
        int experienceYears,
        boolean active,
        List<DayOfWeek> workingDays,
        boolean hasUserAccount) {
}

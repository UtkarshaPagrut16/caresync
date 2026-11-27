package com.caresync.dto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** All time slots of one doctor on one date, each marked available / booked / past. */
public record DoctorSlotsResponse(
        Long doctorId,
        String doctorName,
        LocalDate date,
        DayOfWeek dayOfWeek,
        boolean working,
        String message,
        LocalTime workStart,
        LocalTime workEnd,
        Integer slotDurationMinutes,
        List<TimeSlotResponse> slots) {
}

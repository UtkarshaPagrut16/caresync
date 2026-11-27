package com.caresync.dto;

import com.caresync.validation.TimeRangeAware;
import com.caresync.validation.ValidTimeRange;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;

@ValidTimeRange
public record AvailabilityRequest(
        @NotNull(message = "is required") Long doctorId,
        @NotNull(message = "is required") DayOfWeek dayOfWeek,
        @NotNull(message = "is required") LocalTime startTime,
        @NotNull(message = "is required") LocalTime endTime,
        @NotNull(message = "is required")
        @Min(value = 5, message = "must be at least 5 minutes")
        @Max(value = 240, message = "must be at most 240 minutes")
        Integer slotDurationMinutes,
        Boolean active) implements TimeRangeAware {
}

package com.caresync.validation;

import java.time.LocalTime;

/** Implemented by request DTOs that carry a start time, end time and slot length. */
public interface TimeRangeAware {

    LocalTime startTime();

    LocalTime endTime();

    Integer slotDurationMinutes();
}

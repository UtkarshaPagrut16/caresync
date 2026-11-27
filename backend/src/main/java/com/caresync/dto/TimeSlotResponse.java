package com.caresync.dto;

import java.time.LocalTime;

/** status: AVAILABLE, BOOKED or PAST */
public record TimeSlotResponse(LocalTime startTime, LocalTime endTime, boolean available, String status) {
}

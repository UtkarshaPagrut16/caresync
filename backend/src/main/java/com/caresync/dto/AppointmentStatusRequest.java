package com.caresync.dto;

import com.caresync.entity.AppointmentStatus;
import jakarta.validation.constraints.NotNull;

public record AppointmentStatusRequest(@NotNull(message = "is required") AppointmentStatus status) {
}

package com.caresync.dto;

import jakarta.validation.constraints.NotNull;

/** Body for activating / deactivating a doctor: { "active": false } */
public record StatusChangeRequest(@NotNull(message = "is required") Boolean active) {
}

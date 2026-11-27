package com.caresync.entity;

/**
 * Lifecycle of an appointment:
 * SCHEDULED -> CONFIRMED -> COMPLETED, and SCHEDULED/CONFIRMED -> CANCELLED.
 * COMPLETED and CANCELLED are final. CANCELLED appointments free their time slot.
 */
public enum AppointmentStatus {
    SCHEDULED,
    CONFIRMED,
    COMPLETED,
    CANCELLED;

    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED;
    }
}

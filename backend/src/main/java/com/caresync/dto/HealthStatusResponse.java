package com.caresync.dto;

import java.time.LocalDateTime;

/** Result of GET /api/health: is the API running and can it reach the database? */
public record HealthStatusResponse(
        String application,
        String apiStatus,
        String databaseStatus,
        String databaseProduct,
        LocalDateTime serverTime) {
}

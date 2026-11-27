package com.caresync.controller;

import com.caresync.dto.ApiResponse;
import com.caresync.dto.HealthStatusResponse;
import com.caresync.service.HealthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoint: GET /api/health
 * 200 OK when API and database are both up, 503 Service Unavailable when the database is unreachable.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthStatusResponse>> health() {
        HealthStatusResponse status = healthService.checkHealth();

        if ("UP".equals(status.databaseStatus())) {
            return ResponseEntity.ok(ApiResponse.success("CareSync API and database are running", status));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.failure("CareSync API is running but the database is unreachable", status));
    }
}

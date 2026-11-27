package com.caresync.controller;

import com.caresync.dto.ApiResponse;
import com.caresync.dto.AppointmentResponse;
import com.caresync.dto.DashboardStatsResponse;
import com.caresync.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getStats()));
    }

    /** The 8 most recently booked appointments. */
    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<List<AppointmentResponse>>> recentAppointments() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getRecentAppointments()));
    }
}

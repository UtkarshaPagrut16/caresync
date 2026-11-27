package com.caresync.controller;

import com.caresync.dto.ApiResponse;
import com.caresync.dto.AvailabilityRequest;
import com.caresync.dto.AvailabilityResponse;
import com.caresync.dto.DoctorSlotsResponse;
import com.caresync.service.AvailabilityService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    /** Admin for any doctor; a doctor for their own schedule (checked in the service). */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR')")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> create(@Valid @RequestBody AvailabilityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Availability added successfully", availabilityService.create(request)));
    }

    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> findByDoctor(@PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.success(availabilityService.findByDoctor(doctorId)));
    }

    /** GET /api/availability/doctor/1/slots?date=2026-11-24  (excludeAppointmentId used when rescheduling) */
    @GetMapping("/doctor/{doctorId}/slots")
    public ResponseEntity<ApiResponse<DoctorSlotsResponse>> slots(
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long excludeAppointmentId) {
        return ResponseEntity.ok(ApiResponse.success(availabilityService.getSlots(doctorId, date, excludeAppointmentId)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR')")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> update(@PathVariable Long id,
                                                                    @Valid @RequestBody AvailabilityRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Availability updated successfully",
                availabilityService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        availabilityService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Availability removed", null));
    }
}

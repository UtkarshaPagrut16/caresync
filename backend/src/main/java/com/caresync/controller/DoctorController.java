package com.caresync.controller;

import com.caresync.dto.ApiResponse;
import com.caresync.dto.DoctorRequest;
import com.caresync.dto.DoctorResponse;
import com.caresync.dto.StatusChangeRequest;
import com.caresync.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DoctorResponse>> create(@Valid @RequestBody DoctorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Doctor added successfully", doctorService.create(request)));
    }

    /** GET /api/doctors?search=mehta&specialization=Cardiology&active=true (all filters optional). */
    @GetMapping
    public ResponseEntity<ApiResponse<List<DoctorResponse>>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(ApiResponse.success(doctorService.search(search, specialization, active)));
    }

    @GetMapping("/specializations")
    public ResponseEntity<ApiResponse<List<String>>> specializations() {
        return ResponseEntity.ok(ApiResponse.success(doctorService.specializations()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DoctorResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(doctorService.findById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DoctorResponse>> update(@PathVariable Long id,
                                                              @Valid @RequestBody DoctorRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Doctor updated successfully", doctorService.update(id, request)));
    }

    /** Activate or deactivate: { "active": false } */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DoctorResponse>> setStatus(@PathVariable Long id,
                                                                 @Valid @RequestBody StatusChangeRequest request) {
        DoctorResponse doctor = doctorService.setActive(id, request.active());
        return ResponseEntity.ok(ApiResponse.success(
                request.active() ? "Doctor activated" : "Doctor deactivated", doctor));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        doctorService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Doctor deleted successfully", null));
    }
}

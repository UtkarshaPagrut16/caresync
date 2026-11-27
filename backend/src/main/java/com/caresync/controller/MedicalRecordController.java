package com.caresync.controller;

import com.caresync.dto.ApiResponse;
import com.caresync.dto.MedicalRecordRequest;
import com.caresync.dto.MedicalRecordResponse;
import com.caresync.dto.MedicalRecordUpdateRequest;
import com.caresync.service.MedicalRecordService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Receptionists have no access to medical records (enforced here with @PreAuthorize). */
@RestController
@RequestMapping("/api/medical-records")
@PreAuthorize("hasAnyRole('ADMIN','DOCTOR')")
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MedicalRecordResponse>> create(@Valid @RequestBody MedicalRecordRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Medical record saved successfully", medicalRecordService.create(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MedicalRecordResponse>>> search(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success(medicalRecordService.search(search)));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<ApiResponse<List<MedicalRecordResponse>>> findByPatient(@PathVariable Long patientId) {
        return ResponseEntity.ok(ApiResponse.success(medicalRecordService.findByPatient(patientId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MedicalRecordResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(medicalRecordService.findById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MedicalRecordResponse>> update(@PathVariable Long id,
                                                                     @Valid @RequestBody MedicalRecordUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Medical record updated successfully",
                medicalRecordService.update(id, request)));
    }
}

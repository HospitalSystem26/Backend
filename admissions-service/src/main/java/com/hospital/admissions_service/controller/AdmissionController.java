package com.hospital.admissions_service.controller;

import com.hospital.admissions_service.domain.enums.AdmissionStatus;
import com.hospital.admissions_service.dto.AdmissionResponse;
import com.hospital.admissions_service.dto.AdmitPatientRequest;
import com.hospital.admissions_service.dto.DischargeRequest;
import com.hospital.admissions_service.service.AdmissionsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/admissions", "/api/v1/admissions"})
@RequiredArgsConstructor
public class AdmissionController {

    private final AdmissionsService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<Page<AdmissionResponse>> getAllAdmissions(
            @RequestParam(required = false) AdmissionStatus status,
            Pageable pageable) {
        return ResponseEntity.ok(service.getAllAdmissions(status, pageable));
    }

    @GetMapping("/count")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<Map<String, Long>> countAdmissions(
            @RequestParam(required = false, defaultValue = "ADMITTED") AdmissionStatus status) {
        long count = service.countByStatus(status);
        return ResponseEntity.ok(Map.of("count", count));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<AdmissionResponse> getAdmissionById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getAdmissionById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<AdmissionResponse> admitPatient(@Valid @RequestBody AdmitPatientRequest request) {
        AdmissionResponse response = service.admitPatient(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}/discharge")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    public ResponseEntity<AdmissionResponse> dischargePatient(
            @PathVariable Long id,
            @RequestBody(required = false) DischargeRequest request) {
        AdmissionResponse response = service.dischargePatient(id, request);
        return ResponseEntity.ok(response);
    }
}

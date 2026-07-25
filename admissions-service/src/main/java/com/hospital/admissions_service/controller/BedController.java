package com.hospital.admissions_service.controller;

import com.hospital.admissions_service.dto.BedDTO;
import com.hospital.admissions_service.service.AdmissionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/beds", "/api/v1/beds"})
@RequiredArgsConstructor
public class BedController {

    private final AdmissionsService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<List<BedDTO>> getAllBeds() {
        return ResponseEntity.ok(service.getAllBeds());
    }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE', 'RECEPTIONIST')")
    public ResponseEntity<List<BedDTO>> getAvailableBeds() {
        return ResponseEntity.ok(service.getAvailableBeds());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'NURSE')")
    public ResponseEntity<BedDTO> createBed(@RequestBody Map<String, String> body) {
        String ward = body.get("ward");
        String bedNumber = body.get("bedNumber");
        if (ward == null || bedNumber == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createBed(ward, bedNumber));
    }
}

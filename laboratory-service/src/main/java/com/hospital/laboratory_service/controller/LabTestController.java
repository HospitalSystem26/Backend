package com.hospital.laboratory_service.controller;

import com.hospital.laboratory_service.domain.enums.TestStatus;
import com.hospital.laboratory_service.dto.CreateLabTestRequest;
import com.hospital.laboratory_service.dto.LabTestResponse;
import com.hospital.laboratory_service.dto.UpdateLabTestResultRequest;
import com.hospital.laboratory_service.service.LabTestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/labtests")
@RequiredArgsConstructor
public class LabTestController {

    private final LabTestService labTestService;

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<LabTestResponse> createLabTest(
            @Valid @RequestBody CreateLabTestRequest request,
            Authentication authentication) {
        String doctorId = authentication.getName(); // In our JWT filter, Name is the userId
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(labTestService.createLabTest(request, doctorId));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'NURSE')")
    public ResponseEntity<Page<LabTestResponse>> getAllLabTests(
            @RequestParam(required = false) TestStatus status,
            Pageable pageable) {
        return ResponseEntity.ok(labTestService.getAllLabTests(status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'NURSE', 'PATIENT')")
    public ResponseEntity<LabTestResponse> getLabTestById(@PathVariable UUID id) {
        return ResponseEntity.ok(labTestService.getLabTestById(id));
    }

    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'NURSE', 'PATIENT')")
    public ResponseEntity<List<LabTestResponse>> getLabTestsByPatient(@PathVariable UUID patientId) {
        return ResponseEntity.ok(labTestService.getLabTestsByPatient(patientId));
    }

    @GetMapping("/doctor/{doctorId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<List<LabTestResponse>> getLabTestsByDoctor(@PathVariable UUID doctorId) {
        return ResponseEntity.ok(labTestService.getLabTestsByDoctor(doctorId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    // TODO: Add LAB_TECHNICIAN role once it's added to authentication-service Role enum
    public ResponseEntity<LabTestResponse> updateLabTestResult(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateLabTestResultRequest request) {
        return ResponseEntity.ok(labTestService.updateLabTestResult(id, request));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<Map<String, String>> cancelLabTest(@PathVariable UUID id, Authentication authentication) {
        String currentUserId = authentication.getName();
        String currentUserRole = extractRole(authentication);
        
        labTestService.cancelLabTest(id, currentUserRole, currentUserId);
        return ResponseEntity.ok(Map.of("message", "Lab test cancelled successfully"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteLabTest(@PathVariable UUID id) {
        labTestService.deleteLabTest(id);
        return ResponseEntity.noContent().build();
    }
    
    private String extractRole(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(auth -> auth.startsWith("ROLE_"))
                .map(auth -> auth.substring(5))
                .findFirst()
                .orElse("");
    }
}

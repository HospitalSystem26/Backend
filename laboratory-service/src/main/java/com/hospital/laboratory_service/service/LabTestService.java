package com.hospital.laboratory_service.service;

import com.hospital.laboratory_service.domain.entity.LabTest;
import com.hospital.laboratory_service.domain.enums.TestStatus;
import com.hospital.laboratory_service.dto.CreateLabTestRequest;
import com.hospital.laboratory_service.dto.LabTestResponse;
import com.hospital.laboratory_service.dto.UpdateLabTestResultRequest;
import com.hospital.laboratory_service.exception.ResourceNotFoundException;
import com.hospital.laboratory_service.repository.LabTestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LabTestService {

    private final LabTestRepository labTestRepository;
    private final StatusTransitionValidator statusTransitionValidator;

    @Transactional
    public LabTestResponse createLabTest(CreateLabTestRequest request, String doctorIdStr) {
        log.info("Creating lab test for patient={}", request.patientId());
        UUID doctorId = UUID.fromString(doctorIdStr);
        
        LabTest labTest = LabTest.builder()
                .testName(request.testName())
                .patientId(request.patientId())
                .doctorId(doctorId)
                .notes(request.notes())
                .status(TestStatus.PENDING)
                .build();
                
        LabTest saved = labTestRepository.save(labTest);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<LabTestResponse> getAllLabTests(TestStatus status, Pageable pageable) {
        if (status != null) {
            return labTestRepository.findByStatus(status, pageable).map(this::mapToResponse);
        }
        return labTestRepository.findAll(pageable).map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public LabTestResponse getLabTestById(UUID id) {
        LabTest labTest = getTestOrThrow(id);
        return mapToResponse(labTest);
    }

    @Transactional(readOnly = true)
    public List<LabTestResponse> getLabTestsByPatient(UUID patientId) {
        return labTestRepository.findByPatientId(patientId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<LabTestResponse> getLabTestsByDoctor(UUID doctorId) {
        return labTestRepository.findByDoctorId(doctorId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public LabTestResponse updateLabTestResult(UUID id, UpdateLabTestResultRequest request) {
        log.info("Updating result for lab test={}", id);
        LabTest labTest = getTestOrThrow(id);
        
        // Auto-transition to COMPLETED when result is added
        statusTransitionValidator.validateTransition(labTest.getStatus(), TestStatus.COMPLETED);
        
        labTest.setResult(request.result());
        if (request.notes() != null) {
            labTest.setNotes(request.notes());
        }
        labTest.setStatus(TestStatus.COMPLETED);
        labTest.setCompletedAt(LocalDateTime.now());
        
        return mapToResponse(labTestRepository.save(labTest));
    }

    @Transactional
    public void cancelLabTest(UUID id, String currentUserRole, String currentUserId) {
        log.info("Cancelling lab test={}", id);
        LabTest labTest = getTestOrThrow(id);
        
        if ("DOCTOR".equals(currentUserRole) && !labTest.getDoctorId().toString().equals(currentUserId)) {
            throw new AccessDeniedException("Doctors can only cancel tests they requested");
        }
        
        statusTransitionValidator.validateTransition(labTest.getStatus(), TestStatus.CANCELLED);
        labTest.setStatus(TestStatus.CANCELLED);
        labTestRepository.save(labTest);
    }

    @Transactional
    public void deleteLabTest(UUID id) {
        log.info("Deleting lab test={}", id);
        LabTest labTest = getTestOrThrow(id);
        labTestRepository.delete(labTest);
    }

    private LabTest getTestOrThrow(UUID id) {
        return labTestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Lab test not found with id: " + id));
    }

    private LabTestResponse mapToResponse(LabTest labTest) {
        return new LabTestResponse(
                labTest.getId(),
                labTest.getTestName(),
                labTest.getResult(),
                labTest.getStatus(),
                labTest.getPatientId(),
                labTest.getDoctorId(),
                labTest.getRequestedAt(),
                labTest.getCompletedAt(),
                labTest.getNotes()
        );
    }
}

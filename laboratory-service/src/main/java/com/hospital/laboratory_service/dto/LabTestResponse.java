package com.hospital.laboratory_service.dto;

import com.hospital.laboratory_service.domain.enums.TestStatus;
import java.time.LocalDateTime;
import java.util.UUID;

public record LabTestResponse(
        UUID id,
        String testName,
        String result,
        TestStatus status,
        UUID patientId,
        UUID doctorId,
        LocalDateTime requestedAt,
        LocalDateTime completedAt,
        String notes
) {}

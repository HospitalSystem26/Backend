package com.hospital.laboratory_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateLabTestRequest(
        @NotBlank(message = "Test name is required")
        String testName,
        
        @NotNull(message = "Patient ID is required")
        UUID patientId,
        
        String notes
) {}

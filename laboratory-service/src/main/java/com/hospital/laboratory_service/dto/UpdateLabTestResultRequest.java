package com.hospital.laboratory_service.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateLabTestResultRequest(
        @NotBlank(message = "Result is required")
        String result,
        
        String notes
) {}

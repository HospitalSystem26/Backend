package com.hospital.doctor_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CvExtractRequest {
    @NotBlank(message = "CV text is required")
    private String cvText;
}


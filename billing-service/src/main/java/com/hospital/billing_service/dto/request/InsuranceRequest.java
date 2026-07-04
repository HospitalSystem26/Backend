package com.hospital.billing_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class InsuranceRequest {
    @NotBlank private String provider;
    @NotBlank private String policyNumber;
    @Positive private Double coverageAmount;
}

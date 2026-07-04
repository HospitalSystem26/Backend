package com.hospital.billing_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class DiscountRequest {
    @Positive private Double amount;
    @NotBlank private String reason;
}

package com.hospital.billing_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CashPaymentRequest {
    @Positive private Double amount;
}

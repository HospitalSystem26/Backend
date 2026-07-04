package com.hospital.billing_service.dto.response;

import com.hospital.billing_service.domain.enums.PaymentGateway;
import com.hospital.billing_service.domain.enums.PaymentMethod;
import com.hospital.billing_service.domain.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class PaymentResponse {
    private UUID id;
    private UUID invoiceId;
    private Double amount;
    private String currency;
    private PaymentMethod method;
    private PaymentGateway gateway;
    private PaymentStatus status;
    private String paymentLink;
    private String gatewayReference;
    private LocalDateTime createdAt;
}

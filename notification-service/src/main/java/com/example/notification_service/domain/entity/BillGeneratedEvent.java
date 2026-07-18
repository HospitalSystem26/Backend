package com.example.notification_service.domain.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record BillGeneratedEvent(
    UUID billId,
    UUID patientId,
    String patientEmail,
    BigDecimal totalAmount,
    LocalDateTime eventTimestamp
) {}
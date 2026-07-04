package com.hospital.billing_service.domain.enums;

public enum InvoiceStatus {
    DRAFT,
    ISSUED,
    PAID,
    PARTIALLY_PAID,
    OVERDUE,
    WAIVED,
    CANCELLED
}

package com.hospital.billing_service.dto.response;

import com.hospital.billing_service.domain.enums.InvoiceStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class InvoiceResponse {
    private UUID id;
    private String invoiceNumber;
    private UUID appointmentId;
    private UUID patientId;
    private String patientName;
    private String patientEmail;
    private UUID doctorId;
    private String doctorName;
    private String doctorSpecialty;
    private String appointmentDate;
    private Double consultationFee;
    private Double additionalCharges;
    private Double discountAmount;
    private Double vatAmount;
    private Double totalAmount;
    private Double amountPaid;
    private Double amountDue;
    private Double insuranceCoverageAmount;
    private String insuranceProvider;
    private String currency;
    private InvoiceStatus status;
    private String aiExplanation;
    private String waiverReason;
    private LocalDateTime createdAt;
}

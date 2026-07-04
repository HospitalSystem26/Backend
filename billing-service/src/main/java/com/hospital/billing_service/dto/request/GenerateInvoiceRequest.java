package com.hospital.billing_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.UUID;

@Data
public class GenerateInvoiceRequest {
    @NotNull private UUID appointmentId;
    @NotNull private UUID patientId;
    @NotBlank private String patientName;
    @NotBlank private String patientEmail;
    @NotNull private UUID doctorId;
    @NotBlank private String doctorName;
    @NotBlank private String doctorSpecialty;
    @NotBlank private String appointmentDate;
    @NotNull @Positive private Double consultationFee;
}

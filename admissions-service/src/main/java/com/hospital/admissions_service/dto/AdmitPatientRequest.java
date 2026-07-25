package com.hospital.admissions_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record AdmitPatientRequest(
        @NotBlank(message = "patientId is required")
        String patientId,

        String admittingDoctorId,

        @NotNull(message = "bedId is required")
        Long bedId,

        LocalDateTime expectedDischargeDate,
        String reasonForAdmission,
        String notes
) {}

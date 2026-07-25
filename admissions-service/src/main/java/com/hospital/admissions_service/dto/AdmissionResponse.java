package com.hospital.admissions_service.dto;

import com.hospital.admissions_service.domain.enums.AdmissionStatus;

import java.time.LocalDateTime;

public record AdmissionResponse(
        Long id,
        String patientId,
        String admittingDoctorId,
        BedDTO bed,
        LocalDateTime admissionDate,
        LocalDateTime expectedDischargeDate,
        LocalDateTime actualDischargeDate,
        AdmissionStatus status,
        String reasonForAdmission,
        String notes
) {}

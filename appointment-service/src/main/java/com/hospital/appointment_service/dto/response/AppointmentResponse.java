package com.hospital.appointment_service.dto.response;

import com.hospital.appointment_service.domain.enums.AppointmentStatus;
import com.hospital.appointment_service.domain.enums.AppointmentType;
import com.hospital.appointment_service.domain.enums.CancellationReason;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Data
@Builder
public class AppointmentResponse {
    private UUID id;
    private UUID patientId;
    private String patientName;
    private String patientEmail;
    private UUID doctorId;
    private String doctorName;
    private String doctorSpecialty;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private AppointmentType type;
    private AppointmentStatus status;
    private String reason;
    private String notes;
    private String aiSummary;
    private String meetingLink;
    private CancellationReason cancellationReason;
    private String cancellationNote;
    private Integer cancellationRiskScore;
    private Double consultationFee;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

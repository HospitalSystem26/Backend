package com.example.notification_service.domain.entity;

import java.time.LocalDateTime;
import java.util.UUID;

public record AppointmentEvent(
    UUID appointmentId,
    UUID patientId,
    String patientEmail,
    UUID doctorId,
    String doctorName,
    LocalDateTime appointmentDate,
    String status,      // CREATED, CANCELLED
    LocalDateTime eventTimestamp
) {}
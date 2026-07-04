package com.hospital.appointment_service.domain.entity;

import com.hospital.appointment_service.domain.enums.AppointmentStatus;
import com.hospital.appointment_service.domain.enums.AppointmentType;
import com.hospital.appointment_service.domain.enums.CancellationReason;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "appointments",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"doctor_id", "appointment_date", "start_time"},
                name = "uk_doctor_slot"
        ))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    // References to other services (no FK constraints - microservices)
    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private String patientName;

    @Column(nullable = false)
    private String patientEmail;

    @Column(nullable = false)
    private UUID doctorId;

    @Column(nullable = false)
    private String doctorName;

    @Column(nullable = false)
    private String doctorSpecialty;

    @Column(nullable = false)
    private LocalDate appointmentDate;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AppointmentType type = AppointmentType.IN_PERSON;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AppointmentStatus status = AppointmentStatus.PENDING;

    private String reason; // Patient's reason for visit

    @Column(columnDefinition = "TEXT")
    private String notes; // Doctor's consultation notes (raw)

    @Column(columnDefinition = "TEXT")
    private String aiSummary; // AI-generated clinical summary from notes

    // Telemedicine
    private String meetingLink;

    // Cancellation
    @Enumerated(EnumType.STRING)
    private CancellationReason cancellationReason;

    private String cancellationNote;

    private LocalDateTime cancelledAt;

    // AI prediction score 0-100 (higher = more likely to cancel)
    @Builder.Default
    private Integer cancellationRiskScore = 0;

    // Consultation fee snapshot at booking time
    @Column(nullable = false)
    private Double consultationFee;

    // Reminders
    @Builder.Default
    private Boolean reminder24hSent = false;

    @Builder.Default
    private Boolean reminder1hSent = false;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}

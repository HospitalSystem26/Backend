package com.hospital.admissions_service.domain.entity;

import com.hospital.admissions_service.domain.enums.AdmissionStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "admissions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Admission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "patient_id")
    private String patientId;

    @Column(name = "admitting_doctor_id")
    private String admittingDoctorId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "bed_id", nullable = false)
    private Bed bed;

    @CreationTimestamp
    @Column(nullable = false, updatable = false, name = "admission_date")
    private LocalDateTime admissionDate;

    @Column(name = "expected_discharge_date")
    private LocalDateTime expectedDischargeDate;

    @Column(name = "actual_discharge_date")
    private LocalDateTime actualDischargeDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdmissionStatus status;

    @Column(name = "reason_for_admission")
    private String reasonForAdmission;

    @Column(columnDefinition = "TEXT")
    private String notes;
}

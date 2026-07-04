package com.hospital.billing_service.domain.entity;

import com.hospital.billing_service.domain.enums.InvoiceStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "invoices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String invoiceNumber; // e.g. INV-2026-0001

    // Appointment reference
    @Column(nullable = false, unique = true)
    private UUID appointmentId;

    // Patient info (snapshot)
    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private String patientName;

    @Column(nullable = false)
    private String patientEmail;

    // Doctor info (snapshot)
    @Column(nullable = false)
    private UUID doctorId;

    @Column(nullable = false)
    private String doctorName;

    @Column(nullable = false)
    private String doctorSpecialty;

    @Column(nullable = false)
    private String appointmentDate;

    // Financial fields
    @Column(nullable = false)
    private Double consultationFee;

    @Builder.Default
    private Double additionalCharges = 0.0;

    @Builder.Default
    private Double discountAmount = 0.0;

    @Column(nullable = false)
    private Double vatAmount;

    @Column(nullable = false)
    private Double totalAmount;

    @Builder.Default
    private Double amountPaid = 0.0;

    @Column(nullable = false)
    private String currency;

    // Insurance
    private String insuranceProvider;
    private String insurancePolicyNumber;

    @Builder.Default
    private Double insuranceCoverageAmount = 0.0;

    // Status
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    // AI
    @Column(columnDefinition = "TEXT")
    private String aiExplanation; // Plain-English breakdown for patient

    @Column(columnDefinition = "TEXT")
    private String insuranceClaimLetter; // AI-generated insurance claim

    // Waiver
    private String waiverReason;

    private String notes;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Payment> payments = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    public Double getAmountDue() {
        return Math.max(0, totalAmount - amountPaid - insuranceCoverageAmount);
    }
}

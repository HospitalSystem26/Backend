package com.hospital.billing_service.repository;

import com.hospital.billing_service.domain.entity.Invoice;
import com.hospital.billing_service.domain.enums.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByAppointmentId(UUID appointmentId);
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    Page<Invoice> findByPatientId(UUID patientId, Pageable pageable);
    Page<Invoice> findByDoctorId(UUID doctorId, Pageable pageable);
    Page<Invoice> findByStatus(InvoiceStatus status, Pageable pageable);

    List<Invoice> findByStatusAndCreatedAtBefore(InvoiceStatus status, LocalDateTime cutoff);

    @Query("SELECT SUM(i.amountPaid) FROM Invoice i WHERE i.doctorId = :doctorId AND i.status = 'PAID'")
    Double sumRevenueByDoctor(@Param("doctorId") UUID doctorId);

    @Query("SELECT SUM(i.amountPaid) FROM Invoice i WHERE i.status = 'PAID' " +
           "AND i.createdAt BETWEEN :from AND :to")
    Double sumRevenueByDateRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT COUNT(i) FROM Invoice i WHERE i.status IN ('ISSUED', 'PARTIALLY_PAID', 'OVERDUE')")
    Long countOutstandingInvoices();

    boolean existsByAppointmentId(UUID appointmentId);

    @Query("SELECT i.invoiceNumber FROM Invoice i ORDER BY i.createdAt DESC")
    List<String> findLatestInvoiceNumbers(Pageable pageable);
}

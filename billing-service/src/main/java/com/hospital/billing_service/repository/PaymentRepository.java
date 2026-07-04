package com.hospital.billing_service.repository;

import com.hospital.billing_service.domain.entity.Payment;
import com.hospital.billing_service.domain.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByInvoiceId(UUID invoiceId);
    Optional<Payment> findByGatewayReference(String reference);
    Optional<Payment> findByGatewayTransactionId(String transactionId);
    List<Payment> findByStatus(PaymentStatus status);
}

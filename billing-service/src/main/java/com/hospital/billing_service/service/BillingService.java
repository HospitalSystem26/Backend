package com.hospital.billing_service.service;

import com.hospital.billing_service.dto.request.GenerateInvoiceRequest;
import com.hospital.billing_service.dto.response.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.UUID;

public interface BillingService {
    InvoiceResponse generateInvoice(GenerateInvoiceRequest request);
    InvoiceResponse getInvoiceById(UUID id);
    Page<InvoiceResponse> getPatientInvoices(UUID patientId, Pageable pageable);
    Page<InvoiceResponse> getDoctorInvoices(UUID doctorId, Pageable pageable);
    Page<InvoiceResponse> getAllInvoices(Pageable pageable);

    PaymentResponse initiateFlutterwavePayment(UUID invoiceId);
    PaymentResponse initiatePayazaPayment(UUID invoiceId);
    void recordCashPayment(UUID invoiceId, double amount);

    void handleFlutterwaveWebhook(String transactionId, String reference, String status);
    void handlePayazaWebhook(String reference, String status);

    InvoiceResponse applyDiscount(UUID invoiceId, double discountAmount, String reason);
    InvoiceResponse waiverInvoice(UUID invoiceId, String reason);
    InvoiceResponse addInsurance(UUID invoiceId, String provider, String policyNumber, double coverageAmount);

    byte[] generateInvoicePdf(UUID invoiceId);

    String explainInvoice(UUID invoiceId);
    String generateInsuranceClaim(UUID invoiceId);
    String detectFraud(UUID invoiceId);

    RevenueReportResponse getRevenueReport(LocalDateTime from, LocalDateTime to);
    void markOverdueInvoices();
}

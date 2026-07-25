package com.hospital.billing_service.service.impl;

import com.hospital.billing_service.domain.entity.Invoice;
import com.hospital.billing_service.domain.entity.Payment;
import com.hospital.billing_service.domain.enums.*;
import com.hospital.billing_service.dto.request.*;
import com.hospital.billing_service.dto.response.*;
import com.hospital.billing_service.exception.*;
import com.hospital.billing_service.repository.*;
import com.hospital.billing_service.service.BillingService;
import com.hospital.billing_service.service.ai.GroqAiService;
import com.hospital.billing_service.service.payment.FlutterwaveService;
import com.hospital.billing_service.service.payment.PayazaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class BillingServiceImpl implements BillingService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final FlutterwaveService flutterwaveService;
    private final PayazaService payazaService;
    private final GroqAiService groqAiService;
    private final PdfService pdfService;
    private final com.hospital.billing_service.event.BillGeneratedEventPublisher billGeneratedEventPublisher;

    @Value("${billing.vat.percentage:7.5}")
    private double vatPercentage;

    @Value("${billing.currency:NGN}")
    private String currency;

    // ─────────────────────────────────────────────────────────────────────────
    // Invoice Generation (called by Appointment Service)
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public InvoiceResponse generateInvoice(GenerateInvoiceRequest req) {
        if (invoiceRepository.existsByAppointmentId(req.getAppointmentId())) {
            // Idempotent - return existing invoice
            return toResponse(invoiceRepository.findByAppointmentId(req.getAppointmentId()).get());
        }

        double vat   = req.getConsultationFee() * (vatPercentage / 100);
        double total = req.getConsultationFee() + vat;

        Invoice invoice = Invoice.builder()
                .invoiceNumber(generateInvoiceNumber())
                .appointmentId(req.getAppointmentId())
                .patientId(req.getPatientId())
                .patientName(req.getPatientName())
                .patientEmail(req.getPatientEmail())
                .doctorId(req.getDoctorId())
                .doctorName(req.getDoctorName())
                .doctorSpecialty(req.getDoctorSpecialty())
                .appointmentDate(req.getAppointmentDate())
                .consultationFee(req.getConsultationFee())
                .vatAmount(vat)
                .totalAmount(total)
                .currency(currency)
                .status(InvoiceStatus.ISSUED)
                .build();

        Invoice saved = invoiceRepository.save(invoice);
        billGeneratedEventPublisher.publishBillGenerated(saved);
        log.info("Invoice generated: {} for appointment {}", saved.getInvoiceNumber(), req.getAppointmentId());
        return toResponse(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Invoice Queries
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(UUID id) {
        return toResponse(findInvoiceOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceResponse> getPatientInvoices(UUID patientId, Pageable pageable) {
        return invoiceRepository.findByPatientId(patientId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceResponse> getDoctorInvoices(UUID doctorId, Pageable pageable) {
        return invoiceRepository.findByDoctorId(doctorId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceResponse> getAllInvoices(Pageable pageable) {
        return invoiceRepository.findAll(pageable).map(this::toResponse);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Payment Initiation
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public PaymentResponse initiateFlutterwavePayment(UUID invoiceId) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        validatePayable(invoice);

        Payment payment = flutterwaveService.initiatePayment(invoice, invoice.getPatientEmail());
        payment.setInvoice(invoice);
        Payment saved = paymentRepository.save(payment);

        log.info("Flutterwave payment initiated: ref={} for invoice={}", saved.getGatewayReference(), invoiceId);
        return toPaymentResponse(saved);
    }

    @Override
    public PaymentResponse initiatePayazaPayment(UUID invoiceId) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        validatePayable(invoice);

        Payment payment = payazaService.initiatePayment(invoice, invoice.getPatientEmail());
        payment.setInvoice(invoice);
        Payment saved = paymentRepository.save(payment);

        log.info("Payaza payment initiated: ref={} for invoice={}", saved.getGatewayReference(), invoiceId);
        return toPaymentResponse(saved);
    }

    @Override
    public void recordCashPayment(UUID invoiceId, double amount) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);

        Payment payment = Payment.builder()
                .invoice(invoice)
                .amount(amount)
                .currency(currency)
                .method(PaymentMethod.CASH)
                .gateway(PaymentGateway.CASH)
                .status(PaymentStatus.SUCCESS)
                .paidAt(LocalDateTime.now())
                .build();
        paymentRepository.save(payment);

        updateInvoiceAfterPayment(invoice, amount);
        log.info("Cash payment recorded: {} {} for invoice {}", currency, amount, invoice.getInvoiceNumber());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Webhook Handlers
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public void handleFlutterwaveWebhook(String transactionId, String reference, String status) {
        paymentRepository.findByGatewayReference(reference).ifPresent(payment -> {
            if ("successful".equalsIgnoreCase(status)) {
                boolean verified = flutterwaveService.verifyPayment(transactionId);
                if (verified) {
                    payment.setStatus(PaymentStatus.SUCCESS);
                    payment.setGatewayTransactionId(transactionId);
                    payment.setGatewayStatus(status);
                    payment.setPaidAt(LocalDateTime.now());
                    paymentRepository.save(payment);
                    updateInvoiceAfterPayment(payment.getInvoice(), payment.getAmount());
                    log.info("Flutterwave payment confirmed: ref={}", reference);
                }
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setGatewayStatus(status);
                paymentRepository.save(payment);
            }
        });
    }

    @Override
    public void handlePayazaWebhook(String reference, String status) {
        paymentRepository.findByGatewayReference(reference).ifPresent(payment -> {
            boolean success = "SUCCESSFUL".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status);
            if (success) {
                boolean verified = payazaService.verifyPayment(reference);
                if (verified) {
                    payment.setStatus(PaymentStatus.SUCCESS);
                    payment.setGatewayStatus(status);
                    payment.setPaidAt(LocalDateTime.now());
                    paymentRepository.save(payment);
                    updateInvoiceAfterPayment(payment.getInvoice(), payment.getAmount());
                    log.info("Payaza payment confirmed: ref={}", reference);
                }
            } else {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setGatewayStatus(status);
                paymentRepository.save(payment);
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Invoice Adjustments (Admin)
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public InvoiceResponse applyDiscount(UUID invoiceId, double discountAmount, String reason) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        invoice.setDiscountAmount(discountAmount);
        double newTotal = invoice.getConsultationFee() + invoice.getAdditionalCharges()
                - discountAmount + invoice.getVatAmount();
        invoice.setTotalAmount(Math.max(0, newTotal));
        invoice.setNotes(reason);
        return toResponse(invoiceRepository.save(invoice));
    }

    @Override
    public InvoiceResponse waiverInvoice(UUID invoiceId, String reason) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        invoice.setStatus(InvoiceStatus.WAIVED);
        invoice.setWaiverReason(reason);
        return toResponse(invoiceRepository.save(invoice));
    }

    @Override
    public InvoiceResponse addInsurance(UUID invoiceId, String provider, String policyNumber, double coverageAmount) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        invoice.setInsuranceProvider(provider);
        invoice.setInsurancePolicyNumber(policyNumber);
        invoice.setInsuranceCoverageAmount(coverageAmount);
        return toResponse(invoiceRepository.save(invoice));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PDF
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public byte[] generateInvoicePdf(UUID invoiceId) {
        return pdfService.generateInvoicePdf(findInvoiceOrThrow(invoiceId));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // AI Features
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public String explainInvoice(UUID invoiceId) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        String explanation = groqAiService.explainInvoice(invoice);
        invoice.setAiExplanation(explanation);
        invoiceRepository.save(invoice);
        return explanation;
    }

    @Override
    public String generateInsuranceClaim(UUID invoiceId) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        if (invoice.getInsuranceProvider() == null) {
            throw new BusinessRuleException("No insurance details on this invoice. Add insurance first.");
        }
        String letter = groqAiService.generateInsuranceClaimLetter(invoice);
        invoice.setInsuranceClaimLetter(letter);
        invoiceRepository.save(invoice);
        return letter;
    }

    @Override
    public String detectFraud(UUID invoiceId) {
        Invoice invoice = findInvoiceOrThrow(invoiceId);
        return groqAiService.detectFraud(invoice, 15000.0, 20, 300000.0);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Reports
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public RevenueReportResponse getRevenueReport(LocalDateTime from, LocalDateTime to) {
        Double revenue = invoiceRepository.sumRevenueByDateRange(from, to);
        Long outstanding = invoiceRepository.countOutstandingInvoices();
        return RevenueReportResponse.builder()
                .totalRevenue(revenue != null ? revenue : 0.0)
                .currency(currency)
                .outstandingInvoices(outstanding != null ? outstanding : 0L)
                .from(from)
                .to(to)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Overdue scheduler
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public void markOverdueInvoices() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(30);
        List<Invoice> overdue = invoiceRepository.findByStatusAndCreatedAtBefore(
                InvoiceStatus.ISSUED, cutoff);
        overdue.forEach(inv -> {
            inv.setStatus(InvoiceStatus.OVERDUE);
            invoiceRepository.save(inv);
            log.info("Invoice marked overdue: {}", inv.getInvoiceNumber());
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────
    private Invoice findInvoiceOrThrow(UUID id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + id));
    }

    private void validatePayable(Invoice invoice) {
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new BusinessRuleException("Invoice is already paid.");
        }
        if (invoice.getStatus() == InvoiceStatus.WAIVED ||
            invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new BusinessRuleException("Invoice is " + invoice.getStatus() + " and cannot be paid.");
        }
        if (invoice.getAmountDue() <= 0) {
            throw new BusinessRuleException("No outstanding amount on this invoice.");
        }
    }

    private void updateInvoiceAfterPayment(Invoice invoice, double amount) {
        invoice.setAmountPaid(invoice.getAmountPaid() + amount);
        if (invoice.getAmountDue() <= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
        } else if (invoice.getAmountPaid() > 0) {
            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }
        invoiceRepository.save(invoice);
    }

    private String generateInvoiceNumber() {
        List<String> latest = invoiceRepository.findLatestInvoiceNumbers(PageRequest.of(0, 1));
        int nextNum = 1;
        if (!latest.isEmpty()) {
            try {
                String last = latest.get(0);
                nextNum = Integer.parseInt(last.substring(last.lastIndexOf('-') + 1)) + 1;
            } catch (Exception ignored) {}
        }
        return String.format("INV-%d-%04d", java.time.Year.now().getValue(), nextNum);
    }

    private InvoiceResponse toResponse(Invoice i) {
        return InvoiceResponse.builder()
                .id(i.getId())
                .invoiceNumber(i.getInvoiceNumber())
                .appointmentId(i.getAppointmentId())
                .patientId(i.getPatientId())
                .patientName(i.getPatientName())
                .patientEmail(i.getPatientEmail())
                .doctorId(i.getDoctorId())
                .doctorName(i.getDoctorName())
                .doctorSpecialty(i.getDoctorSpecialty())
                .appointmentDate(i.getAppointmentDate())
                .consultationFee(i.getConsultationFee())
                .additionalCharges(i.getAdditionalCharges())
                .discountAmount(i.getDiscountAmount())
                .vatAmount(i.getVatAmount())
                .totalAmount(i.getTotalAmount())
                .amountPaid(i.getAmountPaid())
                .amountDue(i.getAmountDue())
                .insuranceCoverageAmount(i.getInsuranceCoverageAmount())
                .insuranceProvider(i.getInsuranceProvider())
                .currency(i.getCurrency())
                .status(i.getStatus())
                .aiExplanation(i.getAiExplanation())
                .waiverReason(i.getWaiverReason())
                .createdAt(i.getCreatedAt())
                .build();
    }

    private PaymentResponse toPaymentResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .invoiceId(p.getInvoice().getId())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .method(p.getMethod())
                .gateway(p.getGateway())
                .status(p.getStatus())
                .paymentLink(p.getPaymentLink())
                .gatewayReference(p.getGatewayReference())
                .createdAt(p.getCreatedAt())
                .build();
    }
}

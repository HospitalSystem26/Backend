package com.hospital.billing_service.controller;

import com.hospital.billing_service.dto.request.*;
import com.hospital.billing_service.dto.response.*;
import com.hospital.billing_service.security.JwtUtil;
import com.hospital.billing_service.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
@Tag(name = "Billing Service", description = "Invoice management, Flutterwave & Payaza payments, PDF generation, AI billing features")
@SecurityRequirement(name = "bearerAuth")
public class BillingController {

    private final BillingService billingService;
    private final JwtUtil jwtUtil;

    // ─────────────────────────────────────────────────────────────────────────
    // Invoice Generation (called internally by Appointment Service)
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/generate-invoice")
    @Operation(summary = "Generate invoice after appointment completion (called by Appointment Service)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> generateInvoice(
            @Valid @RequestBody GenerateInvoiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Invoice generated", billingService.generateInvoice(request)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Invoice Queries
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/invoices/{id}")
    @Operation(summary = "Get invoice by ID")
    public ResponseEntity<ApiResponse<InvoiceResponse>> getInvoiceById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Invoice retrieved", billingService.getInvoiceById(id)));
    }

    @GetMapping("/my-invoices")
    @Operation(summary = "Get logged-in patient's invoices (PATIENT)")
    public ResponseEntity<ApiResponse<Page<InvoiceResponse>>> getMyInvoices(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID patientId = UUID.fromString(jwtUtil.extractUserId(authHeader.replace("Bearer ", "")));
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success("Invoices retrieved",
                billingService.getPatientInvoices(patientId, pageable)));
    }

    @GetMapping("/doctor/invoices")
    @Operation(summary = "Get doctor's invoices (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<Page<InvoiceResponse>>> getDoctorInvoices(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID doctorId = UUID.fromString(jwtUtil.extractUserId(authHeader.replace("Bearer ", "")));
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success("Doctor invoices retrieved",
                billingService.getDoctorInvoices(doctorId, pageable)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Payments - Flutterwave
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/invoices/{id}/pay/flutterwave")
    @Operation(summary = "Initiate Flutterwave payment - returns checkout link")
    public ResponseEntity<ApiResponse<PaymentResponse>> payWithFlutterwave(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(
                "Flutterwave payment initiated. Redirect patient to paymentLink.",
                billingService.initiateFlutterwavePayment(id)));
    }

    @PostMapping("/payment/flutterwave/webhook")
    @Operation(summary = "Flutterwave webhook - called by Flutterwave on payment (no auth)")
    public ResponseEntity<Void> flutterwaveWebhook(@RequestBody Map<String, Object> payload) {
        String txId    = String.valueOf(payload.getOrDefault("id", ""));
        String ref     = String.valueOf(payload.getOrDefault("txRef", payload.getOrDefault("tx_ref", "")));
        String status  = String.valueOf(payload.getOrDefault("status", ""));
        billingService.handleFlutterwaveWebhook(txId, ref, status);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/payment/flutterwave/callback")
    @Operation(summary = "Flutterwave redirect callback after payment")
    public ResponseEntity<ApiResponse<String>> flutterwaveCallback(
            @RequestParam(required = false) String tx_ref,
            @RequestParam(required = false) String status) {
        log.info("Flutterwave callback: ref={} status={}", tx_ref, status);
        return ResponseEntity.ok(ApiResponse.success("Payment " + status + ". Your invoice will update shortly.", status));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Payments - Payaza
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/invoices/{id}/pay/payaza")
    @Operation(summary = "Initiate Payaza payment - returns checkout link")
    public ResponseEntity<ApiResponse<PaymentResponse>> payWithPayaza(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(
                "Payaza payment initiated. Redirect patient to paymentLink.",
                billingService.initiatePayazaPayment(id)));
    }

    @PostMapping("/payment/payaza/webhook")
    @Operation(summary = "Payaza webhook - called by Payaza on payment (no auth)")
    public ResponseEntity<Void> payazaWebhook(@RequestBody Map<String, Object> payload) {
        String ref    = String.valueOf(payload.getOrDefault("merchant_reference_code", ""));
        String status = String.valueOf(payload.getOrDefault("transaction_status", ""));
        billingService.handlePayazaWebhook(ref, status);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/payment/payaza/callback")
    @Operation(summary = "Payaza redirect callback after payment")
    public ResponseEntity<ApiResponse<String>> payazaCallback(
            @RequestParam(required = false) String reference,
            @RequestParam(required = false) String status) {
        log.info("Payaza callback: ref={} status={}", reference, status);
        return ResponseEntity.ok(ApiResponse.success("Payment " + status + ". Your invoice will update shortly.", status));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Payments - Cash
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/invoices/{id}/pay/cash")
    @Operation(summary = "Record cash payment (ADMIN or RECEPTIONIST)")
    public ResponseEntity<ApiResponse<Void>> recordCashPayment(
            @PathVariable UUID id,
            @Valid @RequestBody CashPaymentRequest request) {
        billingService.recordCashPayment(id, request.getAmount());
        return ResponseEntity.ok(ApiResponse.success("Cash payment recorded", null));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Invoice Adjustments (Admin)
    // ─────────────────────────────────────────────────────────────────────────

    @PatchMapping("/invoices/{id}/discount")
    @Operation(summary = "Apply discount to invoice (ADMIN)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> applyDiscount(
            @PathVariable UUID id,
            @Valid @RequestBody DiscountRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Discount applied",
                billingService.applyDiscount(id, request.getAmount(), request.getReason())));
    }

    @PatchMapping("/invoices/{id}/waive")
    @Operation(summary = "Waive an invoice (ADMIN)")
    public ResponseEntity<ApiResponse<InvoiceResponse>> waiveInvoice(
            @PathVariable UUID id,
            @RequestParam String reason) {
        return ResponseEntity.ok(ApiResponse.success("Invoice waived",
                billingService.waiverInvoice(id, reason)));
    }

    @PatchMapping("/invoices/{id}/insurance")
    @Operation(summary = "Add insurance coverage to invoice")
    public ResponseEntity<ApiResponse<InvoiceResponse>> addInsurance(
            @PathVariable UUID id,
            @Valid @RequestBody InsuranceRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Insurance added",
                billingService.addInsurance(id, request.getProvider(),
                        request.getPolicyNumber(), request.getCoverageAmount())));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PDF
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/invoices/{id}/pdf")
    @Operation(summary = "Download invoice as PDF")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable UUID id) {
        byte[] pdf = billingService.generateInvoicePdf(id);
        InvoiceResponse invoice = billingService.getInvoiceById(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + invoice.getInvoiceNumber() + ".pdf\"")
                .body(pdf);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // AI Features
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/invoices/{id}/ai/explain")
    @Operation(summary = "AI: Explain invoice in plain English for patient (Groq)")
    public ResponseEntity<ApiResponse<String>> explainInvoice(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Invoice explained",
                billingService.explainInvoice(id)));
    }

    @PostMapping("/invoices/{id}/ai/insurance-claim")
    @Operation(summary = "AI: Generate insurance claim letter (Groq)")
    public ResponseEntity<ApiResponse<String>> generateInsuranceClaim(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Insurance claim letter generated",
                billingService.generateInsuranceClaim(id)));
    }

    @PostMapping("/invoices/{id}/ai/fraud-check")
    @Operation(summary = "AI: Run fraud detection on invoice (ADMIN)")
    public ResponseEntity<ApiResponse<Object>> detectFraud(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Fraud analysis complete",
                billingService.detectFraud(id)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Admin Reports
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/admin/all")
    @Operation(summary = "Get all invoices (ADMIN)")
    public ResponseEntity<ApiResponse<Page<InvoiceResponse>>> getAllInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success("All invoices retrieved",
                billingService.getAllInvoices(pageable)));
    }

    @GetMapping("/admin/revenue-report")
    @Operation(summary = "Get revenue report for date range (ADMIN)")
    public ResponseEntity<ApiResponse<RevenueReportResponse>> getRevenueReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return ResponseEntity.ok(ApiResponse.success("Revenue report generated",
                billingService.getRevenueReport(from, to)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Health
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/health")
    @Operation(summary = "Billing service health check")
    public ResponseEntity<ApiResponse<String>> health() {
        return ResponseEntity.ok(ApiResponse.success("Billing service is running", "OK"));
    }
}

package com.hospital.billing_service.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.hospital.billing_service.domain.entity.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroqAiService {

    @Value("${groq.api.url}")
    private String groqApiUrl;

    @Value("${groq.api.key}")
    private String groqApiKey;

    @Value("${groq.model}")
    private String groqModel;

    @Value("${billing.hospital.name}")
    private String hospitalName;

    private final RestTemplate restTemplate;

    // ─────────────────────────────────────────────────────────────────────────
    // 1. AI Invoice Explainer - plain English for patients
    // ─────────────────────────────────────────────────────────────────────────
    public String explainInvoice(Invoice invoice) {
        String prompt = String.format("""
                You are a patient-friendly billing assistant for %s hospital.
                Explain the following medical invoice in simple, clear, friendly language
                that a non-medical person can easily understand.
                Mention what each charge is for, what VAT means, and what they need to pay.
                
                Invoice Details:
                - Invoice Number: %s
                - Patient: %s
                - Doctor: %s (%s)
                - Appointment Date: %s
                - Consultation Fee: %s %.2f
                - Additional Charges: %s %.2f
                - Discount: %s %.2f
                - VAT (%.1f%%): %s %.2f
                - Total Amount: %s %.2f
                - Insurance Coverage: %s %.2f
                - Amount You Owe: %s %.2f
                
                Write 3-4 short friendly paragraphs. No bullet points. No jargon.
                """,
                hospitalName,
                invoice.getInvoiceNumber(),
                invoice.getPatientName(),
                invoice.getDoctorName(), invoice.getDoctorSpecialty(),
                invoice.getAppointmentDate(),
                invoice.getCurrency(), invoice.getConsultationFee(),
                invoice.getCurrency(), invoice.getAdditionalCharges(),
                invoice.getCurrency(), invoice.getDiscountAmount(),
                7.5, invoice.getCurrency(), invoice.getVatAmount(),
                invoice.getCurrency(), invoice.getTotalAmount(),
                invoice.getCurrency(), invoice.getInsuranceCoverageAmount(),
                invoice.getCurrency(), invoice.getAmountDue()
        );

        return callGroq(prompt);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. Insurance Claim Letter Generator
    // ─────────────────────────────────────────────────────────────────────────
    public String generateInsuranceClaimLetter(Invoice invoice) {
        String prompt = String.format("""
                Write a formal medical insurance claim letter for the following hospital visit.
                The letter should be professional, include all relevant medical billing details,
                and be addressed to the insurance company.
                
                Hospital: %s
                Patient Name: %s
                Insurance Provider: %s
                Policy Number: %s
                Doctor: %s
                Specialty: %s
                Date of Service: %s
                Invoice Number: %s
                Consultation Fee: %s %.2f
                Additional Charges: %s %.2f
                Total Billed: %s %.2f
                Amount Claimed from Insurance: %s %.2f
                
                Write a complete, ready-to-submit formal claim letter.
                Include reference to the service date, diagnosis (as consultation for medical evaluation),
                and request for reimbursement.
                """,
                hospitalName,
                invoice.getPatientName(),
                invoice.getInsuranceProvider() != null ? invoice.getInsuranceProvider() : "Insurance Company",
                invoice.getInsurancePolicyNumber() != null ? invoice.getInsurancePolicyNumber() : "N/A",
                invoice.getDoctorName(),
                invoice.getDoctorSpecialty(),
                invoice.getAppointmentDate(),
                invoice.getInvoiceNumber(),
                invoice.getCurrency(), invoice.getConsultationFee(),
                invoice.getCurrency(), invoice.getAdditionalCharges(),
                invoice.getCurrency(), invoice.getTotalAmount(),
                invoice.getCurrency(), invoice.getInsuranceCoverageAmount()
        );

        return callGroq(prompt);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Fraud Detection
    // ─────────────────────────────────────────────────────────────────────────
    public String detectFraud(Invoice invoice, double averageFeeForSpecialty,
                               int invoicesThisMonth, double totalBilledThisMonth) {
        String prompt = String.format("""
                You are a medical billing fraud detection AI.
                Analyze the following invoice and flag any suspicious patterns.
                
                Invoice: %s
                Consultation Fee: %.2f (Average for %s: %.2f)
                Additional Charges: %.2f
                Total: %.2f
                Doctor invoices this month: %d
                Doctor total billed this month: %.2f
                
                Respond with valid JSON only:
                {
                  "riskLevel": "LOW|MEDIUM|HIGH",
                  "flags": ["flag1", "flag2"],
                  "recommendation": "brief recommendation",
                  "requiresReview": true/false
                }
                """,
                invoice.getInvoiceNumber(),
                invoice.getConsultationFee(), invoice.getDoctorSpecialty(), averageFeeForSpecialty,
                invoice.getAdditionalCharges(), invoice.getTotalAmount(),
                invoicesThisMonth, totalBilledThisMonth
        );

        String raw = callGroq(prompt);
        try {
            return raw.replaceAll("```json", "").replaceAll("```", "").trim();
        } catch (Exception e) {
            return "{\"riskLevel\":\"LOW\",\"flags\":[],\"recommendation\":\"No issues detected\",\"requiresReview\":false}";
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Core Groq HTTP call
    // ─────────────────────────────────────────────────────────────────────────
    private String callGroq(String userPrompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(groqApiKey);

        Map<String, Object> body = Map.of(
                "model", groqModel,
                "messages", List.of(
                        Map.of("role", "system", "content",
                                "You are a medical billing AI assistant. Be accurate, professional, and patient-friendly when explaining charges."),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "max_tokens", 4024,
                "temperature", 0.5,
                "reasoning_effort", "none"

        );

        try {
            ResponseEntity<JsonNode> response = restTemplate.postForEntity(
                    groqApiUrl, new HttpEntity<>(body, headers), JsonNode.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody()
                        .path("choices").get(0)
                        .path("message").path("content").asText();
            }
        } catch (Exception e) {
            log.error("Groq API call failed: {}", e.getMessage());
        }
        return "AI service temporarily unavailable.";
    }
}

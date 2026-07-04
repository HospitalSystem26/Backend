package com.hospital.billing_service.service.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.hospital.billing_service.domain.entity.Invoice;
import com.hospital.billing_service.domain.entity.Payment;
import com.hospital.billing_service.domain.enums.PaymentGateway;
import com.hospital.billing_service.domain.enums.PaymentMethod;
import com.hospital.billing_service.domain.enums.PaymentStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FlutterwaveService {

    @Value("${flutterwave.secret-key}")
    private String secretKey;

    @Value("${flutterwave.base-url}")
    private String baseUrl;

    @Value("${flutterwave.redirect-url}")
    private String redirectUrl;

    private final RestTemplate restTemplate;

    /**
     * Initiates a Flutterwave payment and returns the checkout link.
     */
    public Payment initiatePayment(Invoice invoice, String customerEmail) {
        String reference = "HOSP-FLW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(secretKey);

        Map<String, Object> body = Map.of(
                "tx_ref",       reference,
                "amount",       invoice.getAmountDue(),
                "currency",     invoice.getCurrency(),
                "redirect_url", redirectUrl,
                "meta",         Map.of("invoice_id", invoice.getId().toString()),
                "customer", Map.of(
                        "email",      customerEmail,
                        "name",       invoice.getPatientName()
                ),
                "customizations", Map.of(
                        "title",       "Hospital Bill Payment",
                        "description", "Payment for invoice " + invoice.getInvoiceNumber(),
                        "logo",        "https://yourhospital.com/logo.png"
                )
        );

        try {
            ResponseEntity<JsonNode> response = restTemplate.postForEntity(
                    baseUrl + "/payments", new HttpEntity<>(body, headers), JsonNode.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                String paymentLink = response.getBody().path("data").path("link").asText();
                return Payment.builder()
                        .invoice(invoice)
                        .amount(invoice.getAmountDue())
                        .currency(invoice.getCurrency())
                        .method(PaymentMethod.CARD)
                        .gateway(PaymentGateway.FLUTTERWAVE)
                        .status(PaymentStatus.PENDING)
                        .gatewayReference(reference)
                        .paymentLink(paymentLink)
                        .build();
            }
        } catch (Exception e) {
            log.error("Flutterwave payment initiation failed: {}", e.getMessage());
            throw new RuntimeException("Failed to initiate Flutterwave payment: " + e.getMessage());
        }

        throw new RuntimeException("Flutterwave payment initiation returned unexpected response");
    }

    /**
     * Verifies a payment using the Flutterwave transaction ID.
     * Called from the webhook or callback.
     */
    public boolean verifyPayment(String transactionId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(secretKey);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/transactions/" + transactionId + "/verify",
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    JsonNode.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                String status = response.getBody().path("data").path("status").asText();
                return "successful".equalsIgnoreCase(status);
            }
        } catch (Exception e) {
            log.error("Flutterwave verification failed for tx={}: {}", transactionId, e.getMessage());
        }
        return false;
    }
}

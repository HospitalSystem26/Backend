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
public class PayazaService {

    @Value("${payaza.api-key}")
    private String apiKey;

    @Value("${payaza.base-url}")
    private String baseUrl;

    @Value("${payaza.redirect-url}")
    private String redirectUrl;

    private final RestTemplate restTemplate;

    /**
     * Initiates a Payaza checkout and returns the payment link.
     * Payaza is strong for bank transfers and USSD in Nigeria.
     */
    public Payment initiatePayment(Invoice invoice, String customerEmail) {
        String reference = "HOSP-PAZ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Payaza " + apiKey);

        Map<String, Object> body = Map.of(
                "transaction_type",         "INVOICE",
                "requested_amount",         invoice.getAmountDue(),
                "currency_code",            invoice.getCurrency(),
                "merchant_reference_code",  reference,
                "description",              "Hospital invoice " + invoice.getInvoiceNumber(),
                "return_url",               redirectUrl,
                "email_address",            customerEmail,
                "first_name",               invoice.getPatientName().split(" ")[0],
                "last_name",                invoice.getPatientName().contains(" ")
                                            ? invoice.getPatientName().split(" ")[1] : ""
        );

        try {
            ResponseEntity<JsonNode> response = restTemplate.postForEntity(
                    baseUrl + "/v1/checkouts/initialize",
                    new HttpEntity<>(body, headers), JsonNode.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode data = response.getBody().path("data");
                String paymentLink = data.path("checkout_url").asText();

                return Payment.builder()
                        .invoice(invoice)
                        .amount(invoice.getAmountDue())
                        .currency(invoice.getCurrency())
                        .method(PaymentMethod.BANK_TRANSFER)
                        .gateway(PaymentGateway.PAYAZA)
                        .status(PaymentStatus.PENDING)
                        .gatewayReference(reference)
                        .paymentLink(paymentLink)
                        .build();
            }
        } catch (Exception e) {
            log.error("Payaza payment initiation failed: {}", e.getMessage());
            throw new RuntimeException("Failed to initiate Payaza payment: " + e.getMessage());
        }

        throw new RuntimeException("Payaza payment initiation returned unexpected response");
    }

    /**
     * Verifies a Payaza payment using the merchant reference.
     */
    public boolean verifyPayment(String reference) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Payaza " + apiKey);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v1/checkouts/query/" + reference,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    JsonNode.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                String status = response.getBody().path("data").path("transaction_status").asText();
                return "SUCCESSFUL".equalsIgnoreCase(status) || "SUCCESS".equalsIgnoreCase(status);
            }
        } catch (Exception e) {
            log.error("Payaza verification failed for ref={}: {}", reference, e.getMessage());
        }
        return false;
    }
}

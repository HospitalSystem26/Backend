package com.hospital.doctor_service.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

/**
 * HTTP client for communicating with Dan's Patient Service.
 * Used to verify a patient exists before allowing a review submission.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PatientServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.patient-service.url:http://patient-service:8082}")
    private String patientServiceUrl;

    /**
     * Check if a patient exists in the Patient Service.
     * Returns true if found, false if unavailable (fail-open for resilience).
     */
    public boolean patientExists(UUID patientId, String bearerToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(bearerToken.replace("Bearer ", ""));
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<Void> response = restTemplate.exchange(
                    patientServiceUrl + "/api/v1/patients/" + patientId + "/exists",
                    HttpMethod.GET,
                    entity,
                    Void.class
            );
            return response.getStatusCode() == HttpStatus.OK;
        } catch (Exception e) {
            log.warn("Patient Service unreachable, skipping patient validation: {}", e.getMessage());
            return true; // fail-open: don't block the flow if patient service is down
        }
    }
}

package com.hospital.appointment_service.client;

import com.hospital.appointment_service.domain.entity.Appointment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class BillingServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.billing-service.url}")
    private String billingServiceUrl;

    /**
     * Fires an invoice generation request to the Billing Service
     * when an appointment is marked as COMPLETED.
     * Forwards the caller's JWT so billing-service can authenticate the request.
     */
    public void triggerInvoiceGeneration(Appointment appointment, String authorizationHeader) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (authorizationHeader != null) {
                headers.set("Authorization", authorizationHeader);
            }

            Map<String, Object> body = Map.of(
                    "appointmentId",  appointment.getId().toString(),
                    "patientId",      appointment.getPatientId().toString(),
                    "patientName",    appointment.getPatientName(),
                    "patientEmail",   appointment.getPatientEmail(),
                    "doctorId",       appointment.getDoctorId().toString(),
                    "doctorName",     appointment.getDoctorName(),
                    "doctorSpecialty",appointment.getDoctorSpecialty(),
                    "appointmentDate",appointment.getAppointmentDate().toString(),
                    "consultationFee",appointment.getConsultationFee()
            );

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(
                    billingServiceUrl + "/api/v1/billing/generate-invoice",
                    entity, Void.class);

            log.info("Invoice generation triggered for appointment={}", appointment.getId());
        } catch (Exception e) {
            log.warn("Billing service unreachable, invoice not triggered: {}", e.getMessage());
        }
    }
}


package com.hospital.appointment_service.client;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DoctorServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.doctor-service.url}")
    private String doctorServiceUrl;

    public JsonNode getDoctorById(UUID doctorId) {
        try {
            ResponseEntity<JsonNode> response = restTemplate.getForEntity(
                    doctorServiceUrl + "/api/v1/doctors/" + doctorId, JsonNode.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody().path("data");
            }
        } catch (Exception e) {
            log.error("Failed to fetch doctor {}: {}", doctorId, e.getMessage());
        }
        return null;
    }

    public boolean isDoctorAvailable(UUID doctorId, LocalDate date, LocalTime startTime) {
        try {
            ResponseEntity<JsonNode> availResponse = restTemplate.getForEntity(
                    doctorServiceUrl + "/api/v1/doctors/" + doctorId + "/availability",
                    JsonNode.class);

            if (availResponse.getStatusCode() != HttpStatus.OK || availResponse.getBody() == null) {
                return true; // fail-open
            }

            String dayOfWeek = date.getDayOfWeek().name();
            JsonNode slots = availResponse.getBody().path("data");

            // If doctor has no explicit custom shift records, default to standard working hours (08:00 - 18:00)
            if (slots == null || !slots.isArray() || slots.isEmpty()) {
                LocalTime defaultStart = LocalTime.of(8, 0);
                LocalTime defaultEnd   = LocalTime.of(18, 0);
                return !startTime.isBefore(defaultStart) && startTime.isBefore(defaultEnd);
            }

            for (JsonNode slot : slots) {
                if (slot.path("dayOfWeek").asText().equalsIgnoreCase(dayOfWeek)
                        && slot.path("active").asBoolean(true)) {
                    LocalTime slotStart = LocalTime.parse(slot.path("startTime").asText());
                    LocalTime slotEnd   = LocalTime.parse(slot.path("endTime").asText());
                    if (!startTime.isBefore(slotStart) && startTime.isBefore(slotEnd)) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Could not verify doctor availability, proceeding: {}", e.getMessage());
            return true; // fail-open
        }
        return false;
    }
}

package com.hospital.appointment_service.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.appointment_service.domain.entity.Appointment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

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

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    // ─────────────────────────────────────────────────────────────────────────
    // 1. AI Symptom Triage Chatbot
    // ─────────────────────────────────────────────────────────────────────────
    public String triageSymptoms(String symptoms) {
        String prompt = String.format("""
                You are a medical triage assistant for a hospital appointment system.
                A patient is describing their symptoms. Provide:
                1. Recommended medical specialty to consult
                2. Urgency level (EMERGENCY / HIGH / MEDIUM / LOW)
                3. Brief explanation
                4. Whether they should go to the ER instead of booking an appointment
                
                Respond ONLY with valid JSON:
                {
                  "recommendedSpecialty": "SPECIALTY_NAME",
                  "urgency": "LOW|MEDIUM|HIGH|EMERGENCY",
                  "explanation": "Brief 2-sentence explanation",
                  "goToER": true/false,
                  "erReason": "Reason if goToER is true, else null",
                  "suggestedQuestions": ["Question doctor might ask 1", "Question 2"]
                }
                
                Patient symptoms: "%s"
                """, symptoms);

        return parseJsonResponse(callGroq(prompt), "{\"recommendedSpecialty\":\"GENERAL_PRACTICE\",\"urgency\":\"MEDIUM\",\"explanation\":\"Please consult a general practitioner for proper assessment.\",\"goToER\":false,\"erReason\":null,\"suggestedQuestions\":[]}");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. Smart Scheduling Suggestions
    // ─────────────────────────────────────────────────────────────────────────
    public String suggestBestSlots(List<String> availableSlots, String patientReason, String doctorSpecialty) {
        String prompt = String.format("""
                You are a smart hospital scheduling assistant.
                A patient needs an appointment with a %s doctor for: "%s"
                
                Available slots: %s
                
                Suggest the TOP 3 best slots considering:
                - Morning slots are better for serious conditions
                - First available is usually best for urgent cases
                - Spread suggestions across different days if possible
                
                Respond ONLY with valid JSON:
                {
                  "suggestions": [
                    {"slot": "slot string", "reason": "why this slot is recommended"},
                    {"slot": "slot string", "reason": "why this slot is recommended"},
                    {"slot": "slot string", "reason": "why this slot is recommended"}
                  ],
                  "urgencyNote": "Brief note if condition seems urgent"
                }
                """, doctorSpecialty, patientReason, availableSlots.toString());

        return parseJsonResponse(callGroq(prompt), "{\"suggestions\":[],\"urgencyNote\":\"Please choose any available slot.\"}");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Appointment Summary Generator (Async)
    // ─────────────────────────────────────────────────────────────────────────
    @Async
    public CompletableFuture<String> generateClinicalSummary(Appointment appointment, String rawNotes) {
        String prompt = String.format("""
                You are a medical documentation assistant. Convert the following raw doctor's notes
                into a clean, professional clinical summary suitable for medical records.
                
                Patient: %s
                Doctor: %s (%s)
                Date: %s
                Reason for visit: %s
                
                Raw notes:
                "%s"
                
                Write a structured clinical summary with sections:
                - Chief Complaint
                - Clinical Findings
                - Assessment
                - Plan
                
                Be concise, professional, and use standard medical terminology.
                Write only the summary, no extra text.
                """,
                appointment.getPatientName(),
                appointment.getDoctorName(),
                appointment.getDoctorSpecialty(),
                appointment.getAppointmentDate(),
                appointment.getReason(),
                rawNotes);

        return CompletableFuture.completedFuture(callGroq(prompt));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Cancellation Risk Prediction
    // ─────────────────────────────────────────────────────────────────────────
    public int predictCancellationRisk(int totalAppointments, int previousCancellations,
                                        int previousNoShows, String appointmentType,
                                        String dayOfWeek, String timeOfDay) {
        String prompt = String.format("""
                You are a predictive analytics model for a hospital appointment system.
                Based on the patient's history, predict their cancellation risk score (0-100).
                
                Patient history:
                - Total past appointments: %d
                - Previous cancellations: %d
                - Previous no-shows: %d
                - This appointment type: %s
                - Day of week: %s
                - Time of day: %s
                
                Respond ONLY with a single integer between 0 and 100.
                0 = very unlikely to cancel, 100 = very likely to cancel.
                Consider: high cancellation/no-show ratio = high risk.
                Monday mornings and Friday afternoons tend to have higher no-shows.
                Telemedicine has slightly lower no-show rates than in-person.
                """,
                totalAppointments, previousCancellations, previousNoShows,
                appointmentType, dayOfWeek, timeOfDay);

        try {
            String result = callGroq(prompt).trim().replaceAll("[^0-9]", "");
            int score = Integer.parseInt(result);
            return Math.min(100, Math.max(0, score));
        } catch (Exception e) {
            // Calculate a basic fallback score
            if (totalAppointments == 0) return 10;
            int cancelRate = (previousCancellations + previousNoShows) * 100 / totalAppointments;
            return Math.min(100, cancelRate);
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
                                "You are a medical AI assistant for a hospital management system. Be accurate, professional, and concise."),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "max_tokens", 4096,
                "temperature", 0.4,
                "reasoning_effort", "none"   // ← strips <think> reasoning from content entirely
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
        return null;
    }

    private String parseJsonResponse(String raw, String fallback) {
        try {
            String cleaned = raw.replaceAll("```json", "").replaceAll("```", "").trim();
            objectMapper.readTree(cleaned); // validate
            return cleaned;
        } catch (Exception e) {
            log.error("Failed to parse Groq JSON response: {}", e.getMessage());
            return fallback;
        }
    }
}

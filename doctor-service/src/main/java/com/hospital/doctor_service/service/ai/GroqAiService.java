package com.hospital.doctor_service.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.doctor_service.domain.entity.Doctor;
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
    // 1. AI Bio Generator
    // ─────────────────────────────────────────────────────────────────────────
    public String generateDoctorBio(Doctor doctor) {
        String prompt = String.format("""
                Write a professional and compelling doctor bio for the following doctor.
                The bio should be 3-4 paragraphs, written in third person, warm but authoritative,
                suitable for a hospital website. Do not make up any information not provided.
                
                Name: Dr. %s %s
                Specialty: %s
                Years of Experience: %d
                Qualifications: %s
                Hospital Affiliation: %s
                Consultation Address: %s
                
                Write only the bio, nothing else.
                """,
                doctor.getFirstName(), doctor.getLastName(),
                doctor.getSpecialty().name().replace("_", " "),
                doctor.getYearsOfExperience(),
                doctor.getQualifications() != null ? doctor.getQualifications() : "Not specified",
                doctor.getHospitalAffiliation() != null ? doctor.getHospitalAffiliation() : "Not specified",
                doctor.getConsultationAddress() != null ? doctor.getConsultationAddress() : "Not specified"
        );

        return callGroq(prompt);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 2. Smart CV / Profile Extractor
    // ─────────────────────────────────────────────────────────────────────────
    public Map<String, String> extractFromCv(String cvText) {
        String prompt = String.format("""
                Extract structured information from the following doctor's CV or profile text.
                Return ONLY a valid JSON object with these exact keys (use empty string if not found):
                {
                  "specialty": "",
                  "qualifications": "",
                  "yearsOfExperience": "",
                  "hospitalAffiliation": "",
                  "licenseNumber": ""
                }
                
                CV Text:
                %s
                """, cvText);

        String raw = callGroq(prompt);
        try {
            // Strip markdown fences if present
            String cleaned = raw.replaceAll("```json", "").replaceAll("```", "").trim();
            JsonNode node = objectMapper.readTree(cleaned);
            return objectMapper.convertValue(node, Map.class);
        } catch (Exception e) {
            log.error("Failed to parse CV extraction response: {}", e.getMessage());
            return Map.of("error", "Could not extract information from CV");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 3. Review Sentiment Analysis (Async — runs in background)
    // ─────────────────────────────────────────────────────────────────────────
    @Async
    public CompletableFuture<String> analyzeReviewSentiment(String reviewText, int rating) {
        String prompt = String.format("""
                Analyze the sentiment of the following patient review for a doctor.
                Rating given: %d out of 5.
                Review: "%s"
                
                Respond with ONLY one word: POSITIVE, NEGATIVE, or NEUTRAL.
                Consider both the rating and the text when deciding.
                """, rating, reviewText);

        String result = callGroq(prompt);
        String sentiment = result.trim().toUpperCase();

        // Normalize to expected values
        if (!List.of("POSITIVE", "NEGATIVE", "NEUTRAL").contains(sentiment)) {
            sentiment = rating >= 4 ? "POSITIVE" : rating <= 2 ? "NEGATIVE" : "NEUTRAL";
        }

        return CompletableFuture.completedFuture(sentiment);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // 4. Doctor Recommendation by Symptoms
    // ─────────────────────────────────────────────────────────────────────────
    public String recommendSpecialtyForSymptoms(String symptoms) {
        String prompt = String.format("""
                A patient is describing their symptoms. Based on these symptoms, recommend 
                the most appropriate medical specialty from this list ONLY:
                CARDIOLOGY, DERMATOLOGY, EMERGENCY_MEDICINE, ENDOCRINOLOGY, GASTROENTEROLOGY,
                GENERAL_PRACTICE, GYNECOLOGY, HEMATOLOGY, INFECTIOUS_DISEASE, INTERNAL_MEDICINE,
                NEPHROLOGY, NEUROLOGY, OBSTETRICS, ONCOLOGY, OPHTHALMOLOGY, ORTHOPEDICS,
                OTOLARYNGOLOGY, PEDIATRICS, PSYCHIATRY, PULMONOLOGY, RADIOLOGY, RHEUMATOLOGY,
                SURGERY, UROLOGY
                
                Patient symptoms: "%s"
                
                Respond with a JSON object:
                {
                  "recommendedSpecialty": "SPECIALTY_NAME",
                  "reason": "Brief explanation in 1-2 sentences why this specialty is appropriate",
                  "urgency": "LOW | MEDIUM | HIGH",
                  "urgencyNote": "Brief note about urgency level"
                }
                Return only the JSON, nothing else.
                """, symptoms);

        String raw = callGroq(prompt);
        try {
            String cleaned = raw.replaceAll("```json", "").replaceAll("```", "").trim();
            // Validate it's parseable JSON, then return cleaned string
            objectMapper.readTree(cleaned);
            return cleaned;
        } catch (Exception e) {
            log.error("Failed to parse recommendation response: {}", e.getMessage());
            return """
                    {"recommendedSpecialty":"GENERAL_PRACTICE","reason":"Could not determine specific specialty. A general practitioner can assess and refer.","urgency":"MEDIUM","urgencyNote":"Please consult a doctor promptly."}
                    """;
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
                                "You are a medical AI assistant helping manage a hospital management system. Be accurate, professional, and concise."),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "max_tokens", 1024,
                "temperature", 0.7,
                "reasoning_effort", "none"

        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.postForEntity(groqApiUrl, request, JsonNode.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody()
                        .path("choices").get(0)
                        .path("message")
                        .path("content")
                        .asText();
            }
        } catch (Exception e) {
            log.error("Groq API call failed: {}", e.getMessage());
        }

        return "AI service temporarily unavailable. Please try again later.";
    }
}

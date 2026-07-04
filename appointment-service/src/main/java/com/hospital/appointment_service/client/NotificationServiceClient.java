package com.hospital.appointment_service.client;

import com.hospital.appointment_service.domain.entity.Appointment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationServiceClient {

    private final RestTemplate restTemplate;

    @Value("${services.notification-service.url}")
    private String notificationServiceUrl;

    @Async
    public void sendAppointmentConfirmation(Appointment appointment) {
        sendNotification("APPOINTMENT_CONFIRMATION", Map.of(
                "recipientEmail", appointment.getPatientEmail(),
                "recipientName",  appointment.getPatientName(),
                "doctorName",     appointment.getDoctorName(),
                "date",           appointment.getAppointmentDate().toString(),
                "time",           appointment.getStartTime().toString(),
                "type",           appointment.getType().name(),
                "meetingLink",    appointment.getMeetingLink() != null ? appointment.getMeetingLink() : ""
        ));
    }

    @Async
    public void sendAppointmentCancellation(Appointment appointment) {
        sendNotification("APPOINTMENT_CANCELLATION", Map.of(
                "recipientEmail", appointment.getPatientEmail(),
                "recipientName",  appointment.getPatientName(),
                "doctorName",     appointment.getDoctorName(),
                "date",           appointment.getAppointmentDate().toString(),
                "reason",         appointment.getCancellationReason() != null
                                  ? appointment.getCancellationReason().name() : "N/A"
        ));
    }

    @Async
    public void sendAppointmentReminder(Appointment appointment, String reminderType) {
        sendNotification("APPOINTMENT_REMINDER", Map.of(
                "recipientEmail", appointment.getPatientEmail(),
                "recipientName",  appointment.getPatientName(),
                "doctorName",     appointment.getDoctorName(),
                "date",           appointment.getAppointmentDate().toString(),
                "time",           appointment.getStartTime().toString(),
                "reminderType",   reminderType,
                "meetingLink",    appointment.getMeetingLink() != null ? appointment.getMeetingLink() : ""
        ));
    }

    @Async
    public void sendAppointmentCompleted(Appointment appointment) {
        sendNotification("APPOINTMENT_COMPLETED", Map.of(
                "recipientEmail", appointment.getPatientEmail(),
                "recipientName",  appointment.getPatientName(),
                "doctorName",     appointment.getDoctorName(),
                "appointmentId",  appointment.getId().toString()
        ));
    }

    private void sendNotification(String type, Map<String, String> payload) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> body = Map.of("type", type, "payload", payload);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

            restTemplate.postForEntity(
                    notificationServiceUrl + "/api/v1/notifications/send",
                    entity, Void.class);

            log.info("Notification sent: type={} to={}", type, payload.get("recipientEmail"));
        } catch (Exception e) {
            log.warn("Notification service unreachable for type={}: {}", type, e.getMessage());
            // Don't throw - notification failure should not break the main flow
        }
    }
}

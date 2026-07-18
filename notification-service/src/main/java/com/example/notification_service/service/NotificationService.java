package com.example.notification_service.service;

import com.example.notification_service.domain.entity.AppointmentEvent;
import com.example.notification_service.domain.entity.BillGeneratedEvent;
import com.example.notification_service.domain.entity.NotificationLog;
import com.example.notification_service.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailService emailService;
    private final NotificationLogRepository logRepository;

    public void sendAppointmentConfirmation(AppointmentEvent event) {
        send(event.appointmentId().toString(), event.patientEmail(), "APPOINTMENT_CREATED",
                () -> emailService.sendAppointmentConfirmation(event));
    }

    public void sendAppointmentCancellation(AppointmentEvent event) {
        send(event.appointmentId().toString(), event.patientEmail(), "APPOINTMENT_CANCELLED",
                () -> emailService.sendAppointmentCancellation(event));
    }

    public void sendBillGenerated(BillGeneratedEvent event) {
        send(event.billId().toString(), event.patientEmail(), "BILL_GENERATED",
                () -> emailService.sendBillGenerated(event));
    }

    private void send(String eventId, String recipientEmail, String notificationType, Runnable mailAction) {
        try {
            mailAction.run();
            logRepository.save(NotificationLog.success(eventId, recipientEmail, notificationType));
        } catch (Exception ex) {
            log.error("Failed to send {} notification for event {}", notificationType, eventId, ex);
            logRepository.save(NotificationLog.failure(eventId, recipientEmail, notificationType, ex.getMessage()));
        }
    }
}

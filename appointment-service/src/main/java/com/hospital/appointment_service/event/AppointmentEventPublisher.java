package com.hospital.appointment_service.event;

import com.hospital.appointment_service.domain.entity.Appointment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentEventPublisher {

    private final KafkaTemplate<String, AppointmentEvent> kafkaTemplate;

    @Value("${notification.kafka.topics.appointment-created:appointment-created}")
    private String appointmentCreatedTopic;

    @Value("${notification.kafka.topics.appointment-cancelled:appointment-cancelled}")
    private String appointmentCancelledTopic;

    public void publishAppointmentCreated(Appointment appointment) {
        try {
            AppointmentEvent event = new AppointmentEvent(
                    appointment.getId(),
                    appointment.getPatientId(),
                    appointment.getPatientEmail(),
                    appointment.getDoctorId(),
                    appointment.getDoctorName(),
                    appointment.getAppointmentDate().atTime(appointment.getStartTime()),
                    "CREATED",
                    LocalDateTime.now()
            );
            kafkaTemplate.send(appointmentCreatedTopic, appointment.getId().toString(), event);
            log.info("Published appointment-created event for appointmentId={}", appointment.getId());
        } catch (Exception e) {
            log.error("Failed to publish appointment-created event for appointmentId={}: {}", appointment.getId(), e.getMessage());
        }
    }

    public void publishAppointmentCancelled(Appointment appointment) {
        try {
            AppointmentEvent event = new AppointmentEvent(
                    appointment.getId(),
                    appointment.getPatientId(),
                    appointment.getPatientEmail(),
                    appointment.getDoctorId(),
                    appointment.getDoctorName(),
                    appointment.getAppointmentDate().atTime(appointment.getStartTime()),
                    "CANCELLED",
                    LocalDateTime.now()
            );
            kafkaTemplate.send(appointmentCancelledTopic, appointment.getId().toString(), event);
            log.info("Published appointment-cancelled event for appointmentId={}", appointment.getId());
        } catch (Exception e) {
            log.error("Failed to publish appointment-cancelled event for appointmentId={}: {}", appointment.getId(), e.getMessage());
        }
    }
}

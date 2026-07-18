package com.example.notification_service.listener;

import com.example.notification_service.domain.entity.AppointmentEvent;
import com.example.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentEventListener {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "${notification.kafka.topics.appointment-created}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "appointmentListenerFactory"
    )
    public void handleAppointmentCreated(AppointmentEvent event) {
        log.info("Received appointment-created event for appointment {}", event.appointmentId());
        notificationService.sendAppointmentConfirmation(event);
    }

    @KafkaListener(
            topics = "${notification.kafka.topics.appointment-cancelled}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "appointmentListenerFactory"
    )
    public void handleAppointmentCancelled(AppointmentEvent event) {
        log.info("Received appointment-cancelled event for appointment {}", event.appointmentId());
        notificationService.sendAppointmentCancellation(event);
    }
}

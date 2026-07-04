package com.hospital.appointment_service.service.impl;

import com.hospital.appointment_service.client.NotificationServiceClient;
import com.hospital.appointment_service.domain.entity.Appointment;
import com.hospital.appointment_service.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderScheduler {

    private final AppointmentRepository appointmentRepository;
    private final NotificationServiceClient notificationServiceClient;

    @Scheduled(fixedRate = 1800000)
    @Transactional
    public void send24hReminders() {
        LocalDateTime from = LocalDateTime.now().plusHours(23).plusMinutes(45);
        LocalDateTime to   = LocalDateTime.now().plusHours(24).plusMinutes(15);

        LocalDate date     = from.toLocalDate();
        LocalTime fromTime = from.toLocalTime();
        LocalTime toTime   = to.toLocalTime();

        List<Appointment> appointments = appointmentRepository
                .findAppointmentsNeedingReminder24h(date, fromTime, toTime);

        for (Appointment appt : appointments) {
            notificationServiceClient.sendAppointmentReminder(appt, "24H");
            appt.setReminder24hSent(true);
            appointmentRepository.save(appt);
            log.info("24h reminder sent for appointment={}", appt.getId());
        }
    }

    @Scheduled(fixedRate = 900000)
    @Transactional
    public void send1hReminders() {
        LocalDateTime from = LocalDateTime.now().plusMinutes(45);
        LocalDateTime to   = LocalDateTime.now().plusMinutes(75);

        LocalDate date     = from.toLocalDate();
        LocalTime fromTime = from.toLocalTime();
        LocalTime toTime   = to.toLocalTime();

        List<Appointment> appointments = appointmentRepository
                .findAppointmentsNeedingReminder1h(date, fromTime, toTime);

        for (Appointment appt : appointments) {
            notificationServiceClient.sendAppointmentReminder(appt, "1H");
            appt.setReminder1hSent(true);
            appointmentRepository.save(appt);
            log.info("1h reminder sent for appointment={}", appt.getId());
        }
    }
}
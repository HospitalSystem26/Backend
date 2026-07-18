package com.example.notification_service.service;

import com.example.notification_service.domain.entity.AppointmentEvent;
import com.example.notification_service.domain.entity.BillGeneratedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendAppointmentConfirmation(AppointmentEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(event.patientEmail());
        message.setSubject("Appointment Confirmed");
        message.setText("Your appointment with %s is confirmed for %s."
            .formatted(event.doctorName(), event.appointmentDate()));
        mailSender.send(message);
    }

    public void sendAppointmentCancellation(AppointmentEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(event.patientEmail());
        message.setSubject("Appointment Cancelled");
        message.setText("Your appointment scheduled for %s has been cancelled.".formatted(event.appointmentDate()));
        mailSender.send(message);
    }

    public void sendBillGenerated(BillGeneratedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(event.patientEmail());
        message.setSubject("New Bill Generated");
        message.setText("A new bill of %s has been generated for your account.".formatted(event.totalAmount()));
        mailSender.send(message);
    }
}

package com.hospital.appointment_service.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.hospital.appointment_service.client.BillingServiceClient;
import com.hospital.appointment_service.client.DoctorServiceClient;
import com.hospital.appointment_service.client.NotificationServiceClient;
import com.hospital.appointment_service.domain.entity.Appointment;
import com.hospital.appointment_service.domain.enums.AppointmentStatus;
import com.hospital.appointment_service.domain.enums.AppointmentType;
import com.hospital.appointment_service.dto.request.*;
import com.hospital.appointment_service.dto.response.*;
import com.hospital.appointment_service.exception.AppointmentConflictException;
import com.hospital.appointment_service.exception.BusinessRuleException;
import com.hospital.appointment_service.exception.ResourceNotFoundException;
import com.hospital.appointment_service.repository.AppointmentRepository;
import com.hospital.appointment_service.service.AppointmentService;
import com.hospital.appointment_service.service.ai.GroqAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorServiceClient doctorServiceClient;
    private final NotificationServiceClient notificationServiceClient;
    private final BillingServiceClient billingServiceClient;
    private final GroqAiService groqAiService;
    private final com.hospital.appointment_service.event.AppointmentEventPublisher appointmentEventPublisher;

    @Value("${appointment.cancellation.window.hours:24}")
    private int cancellationWindowHours;

    @Value("${appointment.video.base-url:https://meet.jit.si}")
    private String videoBaseUrl;

    // ─────────────────────────────────────────────────────────────────────────
    // Book Appointment
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public AppointmentResponse bookAppointment(UUID patientId, String patientName,
                                               String patientEmail, BookAppointmentRequest req) {
        // 1. Fetch doctor info
        JsonNode doctor = doctorServiceClient.getDoctorById(req.getDoctorId());
        if (doctor == null) {
            throw new ResourceNotFoundException("Doctor not found: " + req.getDoctorId());
        }

        String doctorName    = doctor.path("fullName").asText();
        String doctorSpecialty = doctor.path("specialty").asText();
        double fee           = doctor.path("consultationFee").asDouble();
        int slotMinutes      = doctor.path("slotDurationMinutes").asInt(30);

        // 2. Check slot not already taken
        boolean slotTaken = appointmentRepository
                .existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusNot(
                        req.getDoctorId(), req.getAppointmentDate(),
                        req.getStartTime(), AppointmentStatus.CANCELLED);
        if (slotTaken) {
            throw new AppointmentConflictException(
                    "This slot is already booked. Please choose another time.");
        }

        // 3. Check doctor availability
        boolean doctorAvailable = doctorServiceClient.isDoctorAvailable(
                req.getDoctorId(), req.getAppointmentDate(), req.getStartTime());
        if (!doctorAvailable) {
            throw new BusinessRuleException("Doctor is not available on the selected date/time.");
        }

        LocalTime endTime = req.getStartTime().plusMinutes(slotMinutes);

        // 4. Generate meeting link for telemedicine
        String meetingLink = null;
        if (req.getType() == AppointmentType.TELEMEDICINE) {
            meetingLink = videoBaseUrl + "/hospital-" + UUID.randomUUID().toString().substring(0, 8);
        }

        // 5. Build and save
        Appointment appointment = Appointment.builder()
                .patientId(patientId)
                .patientName(patientName)
                .patientEmail(patientEmail)
                .doctorId(req.getDoctorId())
                .doctorName(doctorName)
                .doctorSpecialty(doctorSpecialty)
                .appointmentDate(req.getAppointmentDate())
                .startTime(req.getStartTime())
                .endTime(endTime)
                .type(req.getType())
                .status(AppointmentStatus.PENDING)
                .reason(req.getReason())
                .consultationFee(fee)
                .meetingLink(meetingLink)
                .build();

        Appointment saved = appointmentRepository.save(appointment);

        // 6. Predict cancellation risk async
        calculateAndSetCancellationRisk(saved, patientId);

        // 7. Notify patient (async HTTP + Kafka)
        notificationServiceClient.sendAppointmentConfirmation(saved);
        appointmentEventPublisher.publishAppointmentCreated(saved);

        log.info("Appointment booked: id={} patient={} doctor={} date={}",
                saved.getId(), patientName, doctorName, req.getAppointmentDate());

        return toResponse(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Get by ID
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public AppointmentResponse getAppointmentById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Cancel
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public AppointmentResponse cancelAppointment(UUID id, UUID requesterId,
                                                  String requesterRole, CancelRequest req) {
        Appointment appt = findOrThrow(id);

        if (appt.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessRuleException("Appointment is already cancelled.");
        }
        if (appt.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessRuleException("Cannot cancel a completed appointment.");
        }

        // Patients can only cancel within the allowed window
        if ("PATIENT".equals(requesterRole)) {
            LocalDateTime cutoff = LocalDateTime.of(appt.getAppointmentDate(), appt.getStartTime())
                    .minusHours(cancellationWindowHours);
            if (LocalDateTime.now().isAfter(cutoff)) {
                throw new BusinessRuleException(
                        "Cancellations must be made at least " + cancellationWindowHours +
                        " hours before the appointment.");
            }
        }

        appt.setStatus(AppointmentStatus.CANCELLED);
        appt.setCancellationReason(req.getReason());
        appt.setCancellationNote(req.getNote());
        appt.setCancelledAt(LocalDateTime.now());

        Appointment saved = appointmentRepository.save(appt);
        notificationServiceClient.sendAppointmentCancellation(saved);
        appointmentEventPublisher.publishAppointmentCancelled(saved);

        return toResponse(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Reschedule
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public AppointmentResponse rescheduleAppointment(UUID id, UUID requesterId, RescheduleRequest req) {
        Appointment appt = findOrThrow(id);

        if (appt.getStatus() == AppointmentStatus.CANCELLED ||
            appt.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessRuleException("Cannot reschedule a " + appt.getStatus() + " appointment.");
        }

        boolean slotTaken = appointmentRepository
                .existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusNot(
                        appt.getDoctorId(), req.getNewDate(),
                        req.getNewStartTime(), AppointmentStatus.CANCELLED);
        if (slotTaken) {
            throw new AppointmentConflictException("The new slot is already booked.");
        }

        // Calculate new end time (keep same duration)
        long durationMinutes = java.time.Duration.between(appt.getStartTime(), appt.getEndTime()).toMinutes();

        appt.setAppointmentDate(req.getNewDate());
        appt.setStartTime(req.getNewStartTime());
        appt.setEndTime(req.getNewStartTime().plusMinutes(durationMinutes));
        appt.setStatus(AppointmentStatus.RESCHEDULED);

        Appointment saved = appointmentRepository.save(appt);
        notificationServiceClient.sendAppointmentConfirmation(saved);

        return toResponse(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Status Transitions
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public AppointmentResponse confirmAppointment(UUID id) {
        Appointment appt = findOrThrow(id);
        appt.setStatus(AppointmentStatus.CONFIRMED);
        return toResponse(appointmentRepository.save(appt));
    }

    @Override
    public AppointmentResponse completeAppointment(UUID id, String authorizationHeader) {
        Appointment appt = findOrThrow(id);
        appt.setStatus(AppointmentStatus.COMPLETED);
        Appointment saved = appointmentRepository.save(appt);

        // Trigger billing (with auth) and notify patient
        billingServiceClient.triggerInvoiceGeneration(saved, authorizationHeader);
        notificationServiceClient.sendAppointmentCompleted(saved);

        return toResponse(saved);
    }

    @Override
    public AppointmentResponse markNoShow(UUID id) {
        Appointment appt = findOrThrow(id);
        appt.setStatus(AppointmentStatus.NO_SHOW);
        return toResponse(appointmentRepository.save(appt));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Notes & AI Summary
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public AppointmentResponse addNotes(UUID id, NotesRequest request) {
        Appointment appt = findOrThrow(id);
        appt.setNotes(request.getNotes());
        return toResponse(appointmentRepository.save(appt));
    }

    @Override
    public String generateAiSummary(UUID id) {
        Appointment appt = findOrThrow(id);
        if (appt.getNotes() == null || appt.getNotes().isBlank()) {
            throw new BusinessRuleException("No notes found. Add consultation notes before generating a summary.");
        }

        groqAiService.generateClinicalSummary(appt, appt.getNotes())
                .thenAccept(summary -> {
                    appt.setAiSummary(summary);
                    appointmentRepository.save(appt);
                });

        return "AI summary generation started. Refresh the appointment to see the result.";
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Queries
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public Page<AppointmentResponse> getPatientAppointments(UUID patientId, Pageable pageable) {
        return appointmentRepository.findByPatientId(patientId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AppointmentResponse> getDoctorAppointments(UUID doctorId, Pageable pageable) {
        return appointmentRepository.findByDoctorId(doctorId, pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AppointmentResponse> getAllAppointments(Pageable pageable) {
        return appointmentRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponse> getAvailableSlots(UUID doctorId, LocalDate date) {
        JsonNode doctor = doctorServiceClient.getDoctorById(doctorId);
        if (doctor == null) throw new ResourceNotFoundException("Doctor not found: " + doctorId);

        int slotMinutes = doctor.path("slotDurationMinutes").asInt(30);
        String dayOfWeek = date.getDayOfWeek().name();

        // Get doctor's availability for that day
        List<LocalTime> bookedSlots = appointmentRepository
                .findBookedSlotsByDoctorAndDate(doctorId, date);

        // Build all possible slots from doctor's availability (simplified)
        List<SlotResponse> slots = new ArrayList<>();
        LocalTime current = LocalTime.of(8, 0);
        LocalTime end     = LocalTime.of(18, 0);

        while (current.plusMinutes(slotMinutes).compareTo(end) <= 0) {
            boolean available = !bookedSlots.contains(current);
            slots.add(SlotResponse.builder()
                    .startTime(current)
                    .endTime(current.plusMinutes(slotMinutes))
                    .available(available)
                    .build());
            current = current.plusMinutes(slotMinutes);
        }
        return slots;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // AI Features
    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public String triageSymptoms(String symptoms) {
        return groqAiService.triageSymptoms(symptoms);
    }

    @Override
    public String suggestSlots(UUID doctorId, LocalDate date, String reason) {
        JsonNode doctor = doctorServiceClient.getDoctorById(doctorId);
        String specialty = doctor != null ? doctor.path("specialty").asText() : "General Practice";

        List<SlotResponse> slots = getAvailableSlots(doctorId, date);
        List<String> availableSlotStrings = slots.stream()
                .filter(SlotResponse::isAvailable)
                .map(s -> s.getStartTime() + " - " + s.getEndTime())
                .toList();

        if (availableSlotStrings.isEmpty()) {
            return "{\"suggestions\":[], \"urgencyNote\":\"No available slots on this date.\"}";
        }

        return groqAiService.suggestBestSlots(availableSlotStrings, reason, specialty);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────
    private Appointment findOrThrow(UUID id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + id));
    }

    private void calculateAndSetCancellationRisk(Appointment appt, UUID patientId) {
        try {
            List<Appointment> history = appointmentRepository
                    .findByPatientIdAndStatus(patientId, AppointmentStatus.CANCELLED);
            List<Appointment> noShows = appointmentRepository
                    .findByPatientIdAndStatus(patientId, AppointmentStatus.NO_SHOW);
            List<Appointment> allHistory = appointmentRepository
                    .findByPatientId(patientId, Pageable.unpaged()).getContent();

            String timeOfDay = appt.getStartTime().getHour() < 12 ? "morning"
                    : appt.getStartTime().getHour() < 17 ? "afternoon" : "evening";

            int risk = groqAiService.predictCancellationRisk(
                    allHistory.size(), history.size(), noShows.size(),
                    appt.getType().name(), appt.getAppointmentDate().getDayOfWeek().name(), timeOfDay);

            appt.setCancellationRiskScore(risk);
            appointmentRepository.save(appt);
        } catch (Exception e) {
            log.warn("Could not calculate cancellation risk: {}", e.getMessage());
        }
    }

    private AppointmentResponse toResponse(Appointment a) {
        return AppointmentResponse.builder()
                .id(a.getId())
                .patientId(a.getPatientId())
                .patientName(a.getPatientName())
                .patientEmail(a.getPatientEmail())
                .doctorId(a.getDoctorId())
                .doctorName(a.getDoctorName())
                .doctorSpecialty(a.getDoctorSpecialty())
                .appointmentDate(a.getAppointmentDate())
                .startTime(a.getStartTime())
                .endTime(a.getEndTime())
                .type(a.getType())
                .status(a.getStatus())
                .reason(a.getReason())
                .notes(a.getNotes())
                .aiSummary(a.getAiSummary())
                .meetingLink(a.getMeetingLink())
                .cancellationReason(a.getCancellationReason())
                .cancellationNote(a.getCancellationNote())
                .cancellationRiskScore(a.getCancellationRiskScore())
                .consultationFee(a.getConsultationFee())
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}

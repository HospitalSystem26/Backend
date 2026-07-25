package com.hospital.appointment_service.service;

import com.hospital.appointment_service.dto.request.*;
import com.hospital.appointment_service.dto.response.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AppointmentService {

    // Core booking
    AppointmentResponse bookAppointment(UUID patientId, String patientName, String patientEmail,
                                        BookAppointmentRequest request);
    AppointmentResponse getAppointmentById(UUID id);
    AppointmentResponse cancelAppointment(UUID id, UUID requesterId, String requesterRole, CancelRequest request);
    AppointmentResponse rescheduleAppointment(UUID id, UUID requesterId, RescheduleRequest request);

    // Status transitions
    AppointmentResponse confirmAppointment(UUID id);
    AppointmentResponse completeAppointment(UUID id, String authorizationHeader);
    AppointmentResponse markNoShow(UUID id);

    // Notes & summary
    AppointmentResponse addNotes(UUID id, NotesRequest request);
    String generateAiSummary(UUID id);

    // Queries
    Page<AppointmentResponse> getPatientAppointments(UUID patientId, Pageable pageable);
    Page<AppointmentResponse> getDoctorAppointments(UUID doctorId, Pageable pageable);
    Page<AppointmentResponse> getAllAppointments(Pageable pageable);
    List<SlotResponse> getAvailableSlots(UUID doctorId, LocalDate date);

    // AI
    String triageSymptoms(String symptoms);
    String suggestSlots(UUID doctorId, LocalDate date, String reason);
}

package com.hospital.appointment_service;

import com.hospital.appointment_service.domain.entity.Appointment;
import com.hospital.appointment_service.domain.enums.AppointmentStatus;
import com.hospital.appointment_service.domain.enums.AppointmentType;
import com.hospital.appointment_service.domain.enums.CancellationReason;
import com.hospital.appointment_service.dto.request.BookAppointmentRequest;
import com.hospital.appointment_service.dto.request.CancelRequest;
import com.hospital.appointment_service.dto.response.AppointmentResponse;
import com.hospital.appointment_service.exception.AppointmentConflictException;
import com.hospital.appointment_service.exception.BusinessRuleException;
import com.hospital.appointment_service.exception.ResourceNotFoundException;
import com.hospital.appointment_service.repository.AppointmentRepository;
import com.hospital.appointment_service.client.BillingServiceClient;
import com.hospital.appointment_service.client.DoctorServiceClient;
import com.hospital.appointment_service.client.NotificationServiceClient;
import com.hospital.appointment_service.service.ai.GroqAiService;
import com.hospital.appointment_service.service.impl.AppointmentServiceImpl;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock AppointmentRepository appointmentRepository;
    @Mock DoctorServiceClient doctorServiceClient;
    @Mock NotificationServiceClient notificationServiceClient;
    @Mock BillingServiceClient billingServiceClient;
    @Mock GroqAiService groqAiService;

    @InjectMocks AppointmentServiceImpl appointmentService;

    private UUID patientId;
    private UUID doctorId;
    private BookAppointmentRequest bookRequest;
    private Appointment sampleAppointment;
    private ObjectNode doctorJson;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(appointmentService, "cancellationWindowHours", 24);
        ReflectionTestUtils.setField(appointmentService, "videoBaseUrl", "https://meet.jit.si");

        patientId = UUID.randomUUID();
        doctorId  = UUID.randomUUID();

        bookRequest = new BookAppointmentRequest();
        bookRequest.setDoctorId(doctorId);
        bookRequest.setAppointmentDate(LocalDate.now().plusDays(3));
        bookRequest.setStartTime(LocalTime.of(10, 0));
        bookRequest.setType(AppointmentType.IN_PERSON);
        bookRequest.setReason("Chest pain and shortness of breath");

        doctorJson = JsonNodeFactory.instance.objectNode();
        doctorJson.put("fullName", "Dr. Amaka Obi");
        doctorJson.put("specialty", "CARDIOLOGY");
        doctorJson.put("consultationFee", 15000.0);
        doctorJson.put("slotDurationMinutes", 30);

        sampleAppointment = Appointment.builder()
                .id(UUID.randomUUID())
                .patientId(patientId)
                .patientName("Chidi Nwosu")
                .patientEmail("chidi@email.com")
                .doctorId(doctorId)
                .doctorName("Dr. Amaka Obi")
                .doctorSpecialty("CARDIOLOGY")
                .appointmentDate(LocalDate.now().plusDays(3))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(10, 30))
                .type(AppointmentType.IN_PERSON)
                .status(AppointmentStatus.PENDING)
                .reason("Chest pain")
                .consultationFee(15000.0)
                .cancellationRiskScore(0)
                .reminder24hSent(false)
                .reminder1hSent(false)
                .build();
    }

    @Test
    @DisplayName("Should book appointment successfully")
    void shouldBookAppointment() {
        when(doctorServiceClient.getDoctorById(doctorId)).thenReturn(doctorJson);
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusNot(
                any(), any(), any(), any())).thenReturn(false);
        when(doctorServiceClient.isDoctorAvailable(any(), any(), any())).thenReturn(true);
        when(appointmentRepository.save(any())).thenReturn(sampleAppointment);
        when(appointmentRepository.findByPatientIdAndStatus(any(), any())).thenReturn(java.util.List.of());
        when(appointmentRepository.findByPatientId(any(), any())).thenReturn(org.springframework.data.domain.Page.empty());
        when(groqAiService.predictCancellationRisk(anyInt(), anyInt(), anyInt(), any(), any(), any())).thenReturn(15);

        AppointmentResponse response = appointmentService.bookAppointment(
                patientId, "Chidi Nwosu", "chidi@email.com", bookRequest);

        assertThat(response).isNotNull();
        assertThat(response.getDoctorName()).isEqualTo("Dr. Amaka Obi");
        assertThat(response.getStatus()).isEqualTo(AppointmentStatus.PENDING);
    }

    @Test
    @DisplayName("Should throw conflict when slot already taken")
    void shouldThrowConflictWhenSlotTaken() {
        when(doctorServiceClient.getDoctorById(doctorId)).thenReturn(doctorJson);
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusNot(
                any(), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() ->
                appointmentService.bookAppointment(patientId, "Chidi", "chidi@email.com", bookRequest))
                .isInstanceOf(AppointmentConflictException.class)
                .hasMessageContaining("already booked");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException for unknown appointment")
    void shouldThrowWhenAppointmentNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(appointmentRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.getAppointmentById(unknownId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should cancel appointment within window")
    void shouldCancelAppointment() {
        when(appointmentRepository.findById(sampleAppointment.getId()))
                .thenReturn(Optional.of(sampleAppointment));
        when(appointmentRepository.save(any())).thenReturn(sampleAppointment);

        CancelRequest cancelRequest = new CancelRequest();
        cancelRequest.setReason(CancellationReason.PATIENT_REQUEST);
        cancelRequest.setNote("Cannot attend");

        AppointmentResponse response = appointmentService.cancelAppointment(
                sampleAppointment.getId(), patientId, "PATIENT", cancelRequest);

        assertThat(response.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
    }

    @Test
    @DisplayName("Should trigger billing when appointment is completed")
    void shouldTriggerBillingOnComplete() {
        sampleAppointment.setStatus(AppointmentStatus.CONFIRMED);
        when(appointmentRepository.findById(sampleAppointment.getId()))
                .thenReturn(Optional.of(sampleAppointment));
        when(appointmentRepository.save(any())).thenReturn(sampleAppointment);

        appointmentService.completeAppointment(sampleAppointment.getId(), "dummy_token");

        verify(billingServiceClient, times(1)).triggerInvoiceGeneration(any(), any());
        verify(notificationServiceClient, times(1)).sendAppointmentCompleted(any());
    }
}

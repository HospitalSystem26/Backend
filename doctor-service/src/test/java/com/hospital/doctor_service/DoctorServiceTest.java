package com.hospital.doctor_service;

import com.hospital.doctor_service.domain.entity.Doctor;
import com.hospital.doctor_service.domain.enums.DoctorStatus;
import com.hospital.doctor_service.domain.enums.Gender;
import com.hospital.doctor_service.domain.enums.Specialty;
import com.hospital.doctor_service.dto.request.CreateDoctorRequest;
import com.hospital.doctor_service.dto.response.DoctorResponse;
import com.hospital.doctor_service.exception.DuplicateResourceException;
import com.hospital.doctor_service.exception.ResourceNotFoundException;
import com.hospital.doctor_service.repository.AvailabilityRepository;
import com.hospital.doctor_service.repository.BlockedDateRepository;
import com.hospital.doctor_service.repository.DoctorRepository;
import com.hospital.doctor_service.repository.ReviewRepository;
import com.hospital.doctor_service.service.ai.GroqAiService;
import com.hospital.doctor_service.service.impl.CloudinaryService;
import com.hospital.doctor_service.service.impl.DoctorServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

    @Mock DoctorRepository doctorRepository;
    @Mock ReviewRepository reviewRepository;
    @Mock AvailabilityRepository availabilityRepository;
    @Mock BlockedDateRepository blockedDateRepository;
    @Mock GroqAiService groqAiService;
    @Mock CloudinaryService cloudinaryService;

    @InjectMocks
    DoctorServiceImpl doctorService;

    private CreateDoctorRequest validRequest;
    private Doctor savedDoctor;

    @BeforeEach
    void setUp() {
        validRequest = new CreateDoctorRequest();
        validRequest.setUserId(UUID.randomUUID());
        validRequest.setFirstName("Amaka");
        validRequest.setLastName("Obi");
        validRequest.setEmail("amaka@hospital.com");
        validRequest.setPhoneNumber("+2348012345678");
        validRequest.setGender(Gender.FEMALE);
        validRequest.setSpecialty(Specialty.CARDIOLOGY);
        validRequest.setLicenseNumber("MED-001");
        validRequest.setYearsOfExperience(10);
        validRequest.setConsultationFee(15000.0);

        savedDoctor = Doctor.builder()
                .id(UUID.randomUUID())
                .userId(validRequest.getUserId())
                .firstName("Amaka")
                .lastName("Obi")
                .email("amaka@hospital.com")
                .phoneNumber("+2348012345678")
                .gender(Gender.FEMALE)
                .specialty(Specialty.CARDIOLOGY)
                .licenseNumber("MED-001")
                .yearsOfExperience(10)
                .consultationFee(15000.0)
                .status(DoctorStatus.ACTIVE)
                .averageRating(0.0)
                .totalReviews(0)
                .acceptingNewPatients(true)
                .deleted(false)
                .build();
    }

    @Test
    @DisplayName("Should create doctor successfully")
    void shouldCreateDoctor() {
        when(doctorRepository.existsByEmail(any())).thenReturn(false);
        when(doctorRepository.existsByLicenseNumber(any())).thenReturn(false);
        when(doctorRepository.save(any(Doctor.class))).thenReturn(savedDoctor);

        DoctorResponse response = doctorService.createDoctor(validRequest);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("amaka@hospital.com");
        assertThat(response.getSpecialty()).isEqualTo(Specialty.CARDIOLOGY);
        verify(doctorRepository, times(1)).save(any(Doctor.class));
    }

    @Test
    @DisplayName("Should throw DuplicateResourceException when email already exists")
    void shouldThrowWhenEmailExists() {
        when(doctorRepository.existsByEmail("amaka@hospital.com")).thenReturn(true);

        assertThatThrownBy(() -> doctorService.createDoctor(validRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("amaka@hospital.com");

        verify(doctorRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException for unknown doctor ID")
    void shouldThrowWhenDoctorNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(doctorRepository.findByIdAndDeletedFalse(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> doctorService.getDoctorById(unknownId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should get doctor by ID")
    void shouldGetDoctorById() {
        when(doctorRepository.findByIdAndDeletedFalse(savedDoctor.getId()))
                .thenReturn(Optional.of(savedDoctor));

        DoctorResponse response = doctorService.getDoctorById(savedDoctor.getId());

        assertThat(response.getId()).isEqualTo(savedDoctor.getId());
        assertThat(response.getFullName()).isEqualTo("Dr. Amaka Obi");
    }

    @Test
    @DisplayName("Should soft-delete doctor")
    void shouldSoftDeleteDoctor() {
        when(doctorRepository.findByIdAndDeletedFalse(savedDoctor.getId()))
                .thenReturn(Optional.of(savedDoctor));
        when(doctorRepository.save(any(Doctor.class))).thenReturn(savedDoctor);

        doctorService.deleteDoctor(savedDoctor.getId());

        assertThat(savedDoctor.getDeleted()).isTrue();
        assertThat(savedDoctor.getStatus()).isEqualTo(DoctorStatus.INACTIVE);
        verify(doctorRepository).save(savedDoctor);
    }
}

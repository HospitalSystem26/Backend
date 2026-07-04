package com.hospital.doctor_service.service;

import com.hospital.doctor_service.domain.enums.DoctorStatus;
import com.hospital.doctor_service.domain.enums.Specialty;
import com.hospital.doctor_service.dto.request.*;
import com.hospital.doctor_service.dto.response.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface DoctorService {

    // Profile
    DoctorResponse createDoctor(CreateDoctorRequest request);
    DoctorResponse getDoctorById(UUID id);
    DoctorResponse getDoctorByUserId(UUID userId);
    DoctorResponse updateDoctor(UUID id, UpdateDoctorRequest request);
    void deleteDoctor(UUID id);
    void updateDoctorStatus(UUID id, DoctorStatus status);
    String uploadProfilePhoto(UUID id, MultipartFile file);

    // Search & Browse
    Page<DoctorResponse> getAllDoctors(Pageable pageable);
    Page<DoctorResponse> searchDoctors(Specialty specialty, String name, Pageable pageable);

    // Availability
    List<AvailabilityResponse> setAvailability(UUID doctorId, AvailabilityRequest request);
    List<AvailabilityResponse> getAvailability(UUID doctorId);
    void blockDate(UUID doctorId, BlockedDateRequest request);
    void unblockDate(UUID doctorId, BlockedDateRequest request);

    // Reviews
    ReviewResponse addReview(UUID doctorId, UUID patientId, ReviewRequest request);
    Page<ReviewResponse> getReviews(UUID doctorId, Pageable pageable);
    void flagReview(UUID reviewId, String reason);
    void deleteReview(UUID reviewId);

    // AI
    String generateBio(UUID doctorId);
    Map<String, String> extractFromCv(String cvText);
    String recommendDoctorBySymptoms(String symptoms);
}

package com.hospital.doctor_service.service.impl;

import com.hospital.doctor_service.domain.entity.Availability;
import com.hospital.doctor_service.domain.entity.BlockedDate;
import com.hospital.doctor_service.domain.entity.Doctor;
import com.hospital.doctor_service.domain.entity.Review;
import com.hospital.doctor_service.domain.enums.DoctorStatus;
import com.hospital.doctor_service.domain.enums.Specialty;
import com.hospital.doctor_service.dto.request.*;
import com.hospital.doctor_service.dto.response.*;
import com.hospital.doctor_service.exception.*;
import com.hospital.doctor_service.repository.*;
import com.hospital.doctor_service.service.DoctorService;
import com.hospital.doctor_service.service.ai.GroqAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;
    private final ReviewRepository reviewRepository;
    private final AvailabilityRepository availabilityRepository;
    private final BlockedDateRepository blockedDateRepository;
    private final GroqAiService groqAiService;
    private final CloudinaryService cloudinaryService;

    // ─────────────────────────────────────────────────────────────────────────
    // Profile CRUD
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public DoctorResponse createDoctor(CreateDoctorRequest req) {
        if (doctorRepository.existsByEmail(req.getEmail())) {
            throw new DuplicateResourceException("Doctor with email already exists: " + req.getEmail());
        }
        if (doctorRepository.existsByLicenseNumber(req.getLicenseNumber())) {
            throw new DuplicateResourceException("License number already registered: " + req.getLicenseNumber());
        }

        Doctor doctor = Doctor.builder()
                .userId(req.getUserId())
                .firstName(req.getFirstName())
                .lastName(req.getLastName())
                .email(req.getEmail())
                .phoneNumber(req.getPhoneNumber())
                .gender(req.getGender())
                .specialty(req.getSpecialty())
                .licenseNumber(req.getLicenseNumber())
                .yearsOfExperience(req.getYearsOfExperience())
                .consultationFee(req.getConsultationFee())
                .qualifications(req.getQualifications())
                .hospitalAffiliation(req.getHospitalAffiliation())
                .consultationAddress(req.getConsultationAddress())
                .slotDurationMinutes(req.getSlotDurationMinutes() != null ? req.getSlotDurationMinutes() : 30)
                .status(DoctorStatus.ACTIVE)
                .deleted(false)
                .build();

        return toResponse(doctorRepository.save(doctor));
    }

    @Override
    @Cacheable(value = "doctors", key = "#id")
    @Transactional(readOnly = true)
    public DoctorResponse getDoctorById(UUID id) {
        return toResponse(findDoctorOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public DoctorResponse getDoctorByUserId(UUID userId) {
        Doctor doctor = doctorRepository.findByUserIdAndDeletedFalse(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found for userId: " + userId));
        return toResponse(doctor);
    }

    @Override
    @CacheEvict(value = "doctors", key = "#id")
    public DoctorResponse updateDoctor(UUID id, UpdateDoctorRequest req) {
        Doctor doctor = findDoctorOrThrow(id);

        if (req.getFirstName() != null) doctor.setFirstName(req.getFirstName());
        if (req.getLastName() != null) doctor.setLastName(req.getLastName());
        if (req.getPhoneNumber() != null) doctor.setPhoneNumber(req.getPhoneNumber());
        if (req.getGender() != null) doctor.setGender(req.getGender());
        if (req.getSpecialty() != null) doctor.setSpecialty(req.getSpecialty());
        if (req.getBio() != null) doctor.setBio(req.getBio());
        if (req.getYearsOfExperience() != null) doctor.setYearsOfExperience(req.getYearsOfExperience());
        if (req.getQualifications() != null) doctor.setQualifications(req.getQualifications());
        if (req.getHospitalAffiliation() != null) doctor.setHospitalAffiliation(req.getHospitalAffiliation());
        if (req.getConsultationAddress() != null) doctor.setConsultationAddress(req.getConsultationAddress());
        if (req.getConsultationFee() != null) doctor.setConsultationFee(req.getConsultationFee());
        if (req.getSlotDurationMinutes() != null) doctor.setSlotDurationMinutes(req.getSlotDurationMinutes());
        if (req.getAcceptingNewPatients() != null) doctor.setAcceptingNewPatients(req.getAcceptingNewPatients());

        return toResponse(doctorRepository.save(doctor));
    }

    @Override
    @CacheEvict(value = "doctors", key = "#id")
    public void deleteDoctor(UUID id) {
        Doctor doctor = findDoctorOrThrow(id);
        doctor.setDeleted(true);
        doctor.setStatus(DoctorStatus.INACTIVE);
        doctorRepository.save(doctor);
        log.info("Doctor soft-deleted: {}", id);
    }

    @Override
    @CacheEvict(value = "doctors", key = "#id")
    public void updateDoctorStatus(UUID id, DoctorStatus status) {
        Doctor doctor = findDoctorOrThrow(id);
        doctor.setStatus(status);
        doctorRepository.save(doctor);
        log.info("Doctor {} status updated to {}", id, status);
    }

    @Override
    @CacheEvict(value = "doctors", key = "#id")
    public String uploadProfilePhoto(UUID id, MultipartFile file) {
        Doctor doctor = findDoctorOrThrow(id);
        try {
            String imageUrl = cloudinaryService.uploadDoctorPhoto(file, id);
            doctor.setProfileImageUrl(imageUrl);
            doctorRepository.save(doctor);
            return imageUrl;
        } catch (Exception e) {
            log.error("Photo upload failed for doctor {}: {}", id, e.getMessage());
            throw new RuntimeException("Failed to upload profile photo: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Search & Browse
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public Page<DoctorResponse> getAllDoctors(Pageable pageable) {
        return doctorRepository.findByDeletedFalseAndStatus(DoctorStatus.ACTIVE, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DoctorResponse> searchDoctors(Specialty specialty, String name, Pageable pageable) {
        return doctorRepository.searchDoctors(specialty, name, pageable)
                .map(this::toResponse);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Availability
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public List<AvailabilityResponse> setAvailability(UUID doctorId, AvailabilityRequest request) {
        Doctor doctor = findDoctorOrThrow(doctorId);

        // Replace all existing availability
        availabilityRepository.deleteByDoctorId(doctorId);

        List<Availability> slots = request.getSlots().stream()
                .map(slot -> Availability.builder()
                        .doctor(doctor)
                        .dayOfWeek(slot.getDayOfWeek())
                        .startTime(slot.getStartTime())
                        .endTime(slot.getEndTime())
                        .build())
                .collect(Collectors.toList());

        return availabilityRepository.saveAll(slots).stream()
                .map(this::toAvailabilityResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailabilityResponse> getAvailability(UUID doctorId) {
        List<Availability> existing = availabilityRepository.findByDoctorIdAndActiveTrue(doctorId);
        if (existing.isEmpty()) {
            List<AvailabilityResponse> defaultSlots = new java.util.ArrayList<>();
            for (java.time.DayOfWeek day : java.time.DayOfWeek.values()) {
                defaultSlots.add(AvailabilityResponse.builder()
                        .doctorId(doctorId)
                        .dayOfWeek(day.name())
                        .startTime(java.time.LocalTime.of(8, 0))
                        .endTime(java.time.LocalTime.of(18, 0))
                        .active(true)
                        .build());
            }
            return defaultSlots;
        }
        return existing.stream().map(this::toAvailabilityResponse).collect(Collectors.toList());
    }

    @Override
    public void blockDate(UUID doctorId, BlockedDateRequest request) {
        Doctor doctor = findDoctorOrThrow(doctorId);
        if (blockedDateRepository.existsByDoctorIdAndBlockedDate(doctorId, request.getDate())) {
            throw new DuplicateResourceException("Date already blocked: " + request.getDate());
        }
        blockedDateRepository.save(BlockedDate.builder()
                .doctor(doctor)
                .blockedDate(request.getDate())
                .reason(request.getReason())
                .build());
    }

    @Override
    public void unblockDate(UUID doctorId, BlockedDateRequest request) {
        blockedDateRepository.deleteByDoctorIdAndBlockedDate(doctorId, request.getDate());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Reviews
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    public ReviewResponse addReview(UUID doctorId, UUID patientId, ReviewRequest request) {
        Doctor doctor = findDoctorOrThrow(doctorId);

        if (reviewRepository.existsByDoctorIdAndPatientId(doctorId, patientId)) {
            throw new DuplicateResourceException("You have already reviewed this doctor");
        }

        Review review = Review.builder()
                .doctor(doctor)
                .patientId(patientId)
                .patientName(request.getPatientName())
                .rating(request.getRating())
                .comment(request.getComment())
                .build();

        Review saved = reviewRepository.save(review);

        // AI sentiment analysis runs asynchronously
        if (request.getComment() != null && !request.getComment().isBlank()) {
            groqAiService.analyzeReviewSentiment(request.getComment(), request.getRating())
                    .thenAccept(sentiment -> {
                        saved.setSentiment(sentiment);
                        // Flag negative reviews automatically
                        if ("NEGATIVE".equals(sentiment) && request.getRating() <= 2) {
                            saved.setFlagged(true);
                            saved.setFlagReason("Auto-flagged: negative sentiment detected");
                        }
                        reviewRepository.save(saved);
                    });
        }

        // Recalculate average rating
        recalculateRating(doctor);

        return toReviewResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> getReviews(UUID doctorId, Pageable pageable) {
        return reviewRepository.findByDoctorId(doctorId, pageable)
                .map(this::toReviewResponse);
    }

    @Override
    public void flagReview(UUID reviewId, String reason) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found: " + reviewId));
        review.setFlagged(true);
        review.setFlagReason(reason);
        reviewRepository.save(review);
    }

    @Override
    public void deleteReview(UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found: " + reviewId));
        Doctor doctor = review.getDoctor();
        reviewRepository.delete(review);
        recalculateRating(doctor);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // AI Features
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    @CacheEvict(value = "doctors", key = "#doctorId")
    public String generateBio(UUID doctorId) {
        Doctor doctor = findDoctorOrThrow(doctorId);
        String bio = groqAiService.generateDoctorBio(doctor);
        doctor.setBio(bio);
        doctorRepository.save(doctor);
        return bio;
    }

    @Override
    public Map<String, String> extractFromCv(String cvText) {
        return groqAiService.extractFromCv(cvText);
    }

    @Override
    public String recommendDoctorBySymptoms(String symptoms) {
        return groqAiService.recommendSpecialtyForSymptoms(symptoms);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private Doctor findDoctorOrThrow(UUID id) {
        return doctorRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found: " + id));
    }

    private void recalculateRating(Doctor doctor) {
        List<Review> allReviews = reviewRepository.findByDoctorId(doctor.getId(), Pageable.unpaged()).getContent();
        if (allReviews.isEmpty()) {
            doctor.setAverageRating(0.0);
            doctor.setTotalReviews(0);
        } else {
            double avg = allReviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
            doctor.setAverageRating(Math.round(avg * 10.0) / 10.0);
            doctor.setTotalReviews(allReviews.size());
        }
        doctorRepository.save(doctor);
    }

    private DoctorResponse toResponse(Doctor d) {
        return DoctorResponse.builder()
                .id(d.getId())
                .userId(d.getUserId())
                .firstName(d.getFirstName())
                .lastName(d.getLastName())
                .fullName(d.getFullName())
                .email(d.getEmail())
                .phoneNumber(d.getPhoneNumber())
                .gender(d.getGender())
                .specialty(d.getSpecialty())
                .bio(d.getBio())
                .yearsOfExperience(d.getYearsOfExperience())
                .licenseNumber(d.getLicenseNumber())
                .qualifications(d.getQualifications())
                .profileImageUrl(d.getProfileImageUrl())
                .hospitalAffiliation(d.getHospitalAffiliation())
                .consultationAddress(d.getConsultationAddress())
                .consultationFee(d.getConsultationFee())
                .slotDurationMinutes(d.getSlotDurationMinutes())
                .status(d.getStatus())
                .averageRating(d.getAverageRating())
                .totalReviews(d.getTotalReviews())
                .acceptingNewPatients(d.getAcceptingNewPatients())
                .createdAt(d.getCreatedAt())
                .build();
    }

    private ReviewResponse toReviewResponse(Review r) {
        return ReviewResponse.builder()
                .id(r.getId())
                .patientId(r.getPatientId())
                .patientName(r.getPatientName())
                .rating(r.getRating())
                .comment(r.getComment())
                .sentiment(r.getSentiment())
                .flagged(r.getFlagged())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private AvailabilityResponse toAvailabilityResponse(Availability a) {
        return AvailabilityResponse.builder()
                .id(a.getId())
                .dayOfWeek(a.getDayOfWeek())
                .startTime(a.getStartTime())
                .endTime(a.getEndTime())
                .active(a.getActive())
                .build();
    }
}

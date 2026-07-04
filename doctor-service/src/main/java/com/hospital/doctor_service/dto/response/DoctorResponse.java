package com.hospital.doctor_service.dto.response;

import com.hospital.doctor_service.domain.enums.DoctorStatus;
import com.hospital.doctor_service.domain.enums.Gender;
import com.hospital.doctor_service.domain.enums.Specialty;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class DoctorResponse {
    private UUID id;
    private UUID userId;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phoneNumber;
    private Gender gender;
    private Specialty specialty;
    private String bio;
    private Integer yearsOfExperience;
    private String licenseNumber;
    private String qualifications;
    private String profileImageUrl;
    private String hospitalAffiliation;
    private String consultationAddress;
    private Double consultationFee;
    private Integer slotDurationMinutes;
    private DoctorStatus status;
    private Double averageRating;
    private Integer totalReviews;
    private Boolean acceptingNewPatients;
    private LocalDateTime createdAt;
}

package com.hospital.doctor_service.dto.request;

import com.hospital.doctor_service.domain.enums.Gender;
import com.hospital.doctor_service.domain.enums.Specialty;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UpdateDoctorRequest {
    private String firstName;
    private String lastName;

    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Invalid phone number")
    private String phoneNumber;

    private Gender gender;
    private Specialty specialty;
    private String bio;
    private Integer yearsOfExperience;
    private String qualifications;
    private String hospitalAffiliation;
    private String consultationAddress;

    @Positive(message = "Consultation fee must be positive")
    private Double consultationFee;

    private Integer slotDurationMinutes;
    private Boolean acceptingNewPatients;
}

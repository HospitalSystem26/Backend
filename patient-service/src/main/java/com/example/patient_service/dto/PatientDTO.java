package com.example.patient_service.dto;

import com.example.patient_service.domain.enums.BloodGroup;
import com.example.patient_service.domain.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.util.UUID;

public class PatientDTO {
    public record PatientRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            @NotBlank @Pattern(regexp = "^\\+?[0-9]{7,15}$") String contactNumber,
            @Email String email,
            BloodGroup bloodGroup,
            @Past LocalDate dateOfBirth,
            Gender gender,
            String medicalHistory,
            String address
    ) {}

    public record PatientResponse(
            UUID id,
            String firstName,
            String lastName,
            String contactNumber,
            String email,
            BloodGroup bloodGroup,
            LocalDate dateOfBirth,
            Gender gender,
            String medicalHistory,
            String address
    ) {}
}

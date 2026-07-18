package com.example.patient_service.repository;

import com.example.patient_service.domain.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByContactNumber(String contactNumber);
    Page<Patient> findByLastNameContainingIgnoreCase(String lastName, Pageable pageable);
}

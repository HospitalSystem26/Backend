package com.hospital.doctor_service.repository;

import com.hospital.doctor_service.domain.entity.Availability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AvailabilityRepository extends JpaRepository<Availability, UUID> {
    List<Availability> findByDoctorIdAndActiveTrue(UUID doctorId);
    void deleteByDoctorId(UUID doctorId);
}

package com.hospital.doctor_service.repository;

import com.hospital.doctor_service.domain.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByDoctorId(UUID doctorId, Pageable pageable);
    List<Review> findByDoctorIdAndFlaggedTrue(UUID doctorId);
    Optional<Review> findByDoctorIdAndPatientId(UUID doctorId, UUID patientId);
    boolean existsByDoctorIdAndPatientId(UUID doctorId, UUID patientId);
}

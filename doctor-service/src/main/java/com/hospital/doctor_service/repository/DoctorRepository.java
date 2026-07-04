package com.hospital.doctor_service.repository;

import com.hospital.doctor_service.domain.entity.Doctor;
import com.hospital.doctor_service.domain.enums.DoctorStatus;
import com.hospital.doctor_service.domain.enums.Specialty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, UUID>, JpaSpecificationExecutor<Doctor> {

    Optional<Doctor> findByEmailAndDeletedFalse(String email);

    Optional<Doctor> findByIdAndDeletedFalse(UUID id);

    Optional<Doctor> findByUserIdAndDeletedFalse(UUID userId);

    boolean existsByEmail(String email);

    boolean existsByLicenseNumber(String licenseNumber);

    Page<Doctor> findByDeletedFalseAndStatus(DoctorStatus status, Pageable pageable);

    Page<Doctor> findByDeletedFalseAndSpecialty(Specialty specialty, Pageable pageable);

    @Query("SELECT d FROM Doctor d WHERE d.deleted = false AND d.status = 'ACTIVE' " +
           "AND (:specialty IS NULL OR d.specialty = :specialty) " +
           "AND (:name IS NULL OR LOWER(CONCAT(d.firstName, ' ', d.lastName)) LIKE LOWER(CONCAT('%', :name, '%')))")
    Page<Doctor> searchDoctors(@Param("specialty") Specialty specialty,
                                @Param("name") String name,
                                Pageable pageable);
}

package com.hospital.doctor_service.repository;

import com.hospital.doctor_service.domain.entity.BlockedDate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface BlockedDateRepository extends JpaRepository<BlockedDate, UUID> {
    List<BlockedDate> findByDoctorId(UUID doctorId);
    boolean existsByDoctorIdAndBlockedDate(UUID doctorId, LocalDate date);
    void deleteByDoctorIdAndBlockedDate(UUID doctorId, LocalDate date);
}

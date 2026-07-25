package com.hospital.admissions_service.repository;

import com.hospital.admissions_service.domain.entity.Admission;
import com.hospital.admissions_service.domain.enums.AdmissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    Page<Admission> findByStatus(AdmissionStatus status, Pageable pageable);
    long countByStatus(AdmissionStatus status);
}

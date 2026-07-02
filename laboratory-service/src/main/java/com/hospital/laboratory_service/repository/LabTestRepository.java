package com.hospital.laboratory_service.repository;

import com.hospital.laboratory_service.domain.entity.LabTest;
import com.hospital.laboratory_service.domain.enums.TestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface LabTestRepository extends JpaRepository<LabTest, UUID> {
    
    Page<LabTest> findByStatus(TestStatus status, Pageable pageable);
    
    List<LabTest> findByPatientId(UUID patientId);
    
    List<LabTest> findByDoctorId(UUID doctorId);
}

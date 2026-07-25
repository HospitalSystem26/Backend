package com.hospital.admissions_service.repository;

import com.hospital.admissions_service.domain.entity.Bed;
import com.hospital.admissions_service.domain.enums.BedStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByStatus(BedStatus status);
}

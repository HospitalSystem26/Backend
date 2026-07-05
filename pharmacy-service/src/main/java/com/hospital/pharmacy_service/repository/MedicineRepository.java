package com.hospital.pharmacy_service.repository;

import com.hospital.pharmacy_service.entity.Medicine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface MedicineRepository extends JpaRepository<Medicine, UUID> {

    @Query("SELECT m FROM Medicine m WHERE "
            + "(:name IS NULL OR LOWER(m.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND "
            + "(:supplier IS NULL OR LOWER(m.supplier) LIKE LOWER(CONCAT('%', :supplier, '%')))")
    Page<Medicine> findAllWithFilters(@Param("name") String name,
                                     @Param("supplier") String supplier,
                                     Pageable pageable);

    @Query("SELECT m FROM Medicine m WHERE m.expiryDate BETWEEN :today AND :threshold")
    List<Medicine> findExpiringSoon(@Param("today") LocalDate today,
                                   @Param("threshold") LocalDate threshold);

    List<Medicine> findByQuantityLessThan(int threshold);
}

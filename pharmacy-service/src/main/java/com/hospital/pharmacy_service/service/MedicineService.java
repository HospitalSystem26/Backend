package com.hospital.pharmacy_service.service;

import com.hospital.pharmacy_service.dto.MedicinePriceResponse;
import com.hospital.pharmacy_service.dto.MedicineRequest;
import com.hospital.pharmacy_service.dto.MedicineResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface MedicineService {

    MedicineResponse createMedicine(MedicineRequest request);

    Page<MedicineResponse> getAllMedicines(String name, String supplier, Pageable pageable);

    MedicineResponse getMedicineById(UUID id);

    MedicineResponse updateMedicine(UUID id, MedicineRequest request);

    void deleteMedicine(UUID id);

    List<MedicineResponse> getExpiringSoon();

    List<MedicineResponse> getLowStock(int threshold);

    MedicinePriceResponse getMedicinePrice(UUID id);
}

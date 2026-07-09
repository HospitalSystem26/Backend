package com.hospital.pharmacy_service.service;

import com.hospital.pharmacy_service.dto.MedicinePriceResponse;
import com.hospital.pharmacy_service.dto.MedicineRequest;
import com.hospital.pharmacy_service.dto.MedicineResponse;
import com.hospital.pharmacy_service.entity.Medicine;
import com.hospital.pharmacy_service.exception.MedicineNotFoundException;
import com.hospital.pharmacy_service.repository.MedicineRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MedicineServiceImpl implements MedicineService {

    private final MedicineRepository medicineRepository;

    @Override
    @Transactional
    public MedicineResponse createMedicine(MedicineRequest request) {
        log.info("Creating medicine: {}", request.getName());

        Medicine medicine = Medicine.builder()
                .name(request.getName())
                .quantity(request.getQuantity())
                .expiryDate(request.getExpiryDate())
                .supplier(request.getSupplier())
                .pricePerUnit(request.getPricePerUnit())
                .build();

        Medicine saved = medicineRepository.save(medicine);
        log.info("Medicine created with id: {}", saved.getId());
        return mapToResponse(saved);
    }

    @Override
    public Page<MedicineResponse> getAllMedicines(String name, String supplier, Pageable pageable) {
        log.debug("Fetching medicines — name={}, supplier={}, page={}", name, supplier, pageable);
        return medicineRepository.findAllWithFilters(name, supplier, pageable)
                .map(this::mapToResponse);
    }

    @Override
    public MedicineResponse getMedicineById(UUID id) {
        log.debug("Fetching medicine by id: {}", id);
        Medicine medicine = findMedicineOrThrow(id);
        return mapToResponse(medicine);
    }

    @Override
    @Transactional
    public MedicineResponse updateMedicine(UUID id, MedicineRequest request) {
        log.info("Updating medicine id: {}", id);
        Medicine medicine = findMedicineOrThrow(id);

        medicine.setName(request.getName());
        medicine.setQuantity(request.getQuantity());
        medicine.setExpiryDate(request.getExpiryDate());
        medicine.setSupplier(request.getSupplier());
        medicine.setPricePerUnit(request.getPricePerUnit());

        Medicine updated = medicineRepository.save(medicine);
        log.info("Medicine updated: {}", updated.getId());
        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public void deleteMedicine(UUID id) {
        log.info("Deleting medicine id: {}", id);
        Medicine medicine = findMedicineOrThrow(id);
        medicineRepository.delete(medicine);
        log.info("Medicine deleted: {}", id);
    }

    @Override
    public List<MedicineResponse> getExpiringSoon() {
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(30);
        log.debug("Fetching medicines expiring between {} and {}", today, threshold);
        return medicineRepository.findExpiringSoon(today, threshold).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<MedicineResponse> getLowStock(int threshold) {
        log.debug("Fetching medicines with quantity below {}", threshold);
        return medicineRepository.findByQuantityLessThan(threshold).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public MedicinePriceResponse getMedicinePrice(UUID id) {
        log.debug("Fetching price for medicine id: {}", id);
        Medicine medicine = findMedicineOrThrow(id);
        return MedicinePriceResponse.builder()
                .id(medicine.getId())
                .pricePerUnit(medicine.getPricePerUnit())
                .build();
    }

    // ── Helpers ──

    private Medicine findMedicineOrThrow(UUID id) {
        return medicineRepository.findById(id)
                .orElseThrow(() -> new MedicineNotFoundException("Medicine not found with id: " + id));
    }

    private MedicineResponse mapToResponse(Medicine medicine) {
        return MedicineResponse.builder()
                .id(medicine.getId())
                .name(medicine.getName())
                .quantity(medicine.getQuantity())
                .expiryDate(medicine.getExpiryDate())
                .supplier(medicine.getSupplier())
                .pricePerUnit(medicine.getPricePerUnit())
                .createdAt(medicine.getCreatedAt())
                .updatedAt(medicine.getUpdatedAt())
                .status(computeStatus(medicine))
                .build();
    }

    private String computeStatus(Medicine medicine) {
        if (medicine.getQuantity() == 0) {
            return "Out of Stock";
        }
        if (medicine.getExpiryDate() != null
                && medicine.getExpiryDate().isBefore(LocalDate.now().plusDays(31))) {
            return "Expiring Soon";
        }
        if (medicine.getQuantity() < 10) {
            return "Low Stock";
        }
        return "In Stock";
    }
}

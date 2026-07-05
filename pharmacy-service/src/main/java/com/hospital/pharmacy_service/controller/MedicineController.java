package com.hospital.pharmacy_service.controller;

import com.hospital.pharmacy_service.dto.MedicinePriceResponse;
import com.hospital.pharmacy_service.dto.MedicineRequest;
import com.hospital.pharmacy_service.dto.MedicineResponse;
import com.hospital.pharmacy_service.service.MedicineService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/medicines")
@RequiredArgsConstructor
public class MedicineController {

    private final MedicineService medicineService;

    /**
     * Create a new medicine — ADMIN only.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MedicineResponse> createMedicine(@Valid @RequestBody MedicineRequest request) {
        log.info("POST /medicines — creating medicine: {}", request.getName());
        MedicineResponse response = medicineService.createMedicine(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * List all medicines with optional filters and pagination.
     */
    @GetMapping
    public ResponseEntity<Page<MedicineResponse>> getAllMedicines(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String supplier,
            Pageable pageable) {
        log.info("GET /medicines — name={}, supplier={}", name, supplier);
        Page<MedicineResponse> page = medicineService.getAllMedicines(name, supplier, pageable);
        return ResponseEntity.ok(page);
    }

    /**
     * Get a single medicine by id.
     */
    @GetMapping("/{id}")
    public ResponseEntity<MedicineResponse> getMedicineById(@PathVariable UUID id) {
        log.info("GET /medicines/{}", id);
        MedicineResponse response = medicineService.getMedicineById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Update a medicine — ADMIN only.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MedicineResponse> updateMedicine(@PathVariable UUID id,
                                                           @Valid @RequestBody MedicineRequest request) {
        log.info("PUT /medicines/{}", id);
        MedicineResponse response = medicineService.updateMedicine(id, request);
        return ResponseEntity.ok(response);
    }

    /**
     * Delete a medicine — ADMIN only.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteMedicine(@PathVariable UUID id) {
        log.info("DELETE /medicines/{}", id);
        medicineService.deleteMedicine(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Medicines expiring within the next 30 days.
     */
    @GetMapping("/expiring-soon")
    public ResponseEntity<List<MedicineResponse>> getExpiringSoon() {
        log.info("GET /medicines/expiring-soon");
        List<MedicineResponse> list = medicineService.getExpiringSoon();
        return ResponseEntity.ok(list);
    }

    /**
     * Medicines with quantity below the given threshold (default 10).
     */
    @GetMapping("/low-stock")
    public ResponseEntity<List<MedicineResponse>> getLowStock(
            @RequestParam(defaultValue = "10") int threshold) {
        log.info("GET /medicines/low-stock — threshold={}", threshold);
        List<MedicineResponse> list = medicineService.getLowStock(threshold);
        return ResponseEntity.ok(list);
    }

    /**
     * Lightweight internal endpoint returning only {id, pricePerUnit}.
     * Accessible to any authenticated user (used by Billing Service).
     */
    @GetMapping("/{id}/price")
    public ResponseEntity<MedicinePriceResponse> getMedicinePrice(@PathVariable UUID id) {
        log.info("GET /medicines/{}/price", id);
        MedicinePriceResponse response = medicineService.getMedicinePrice(id);
        return ResponseEntity.ok(response);
    }
}

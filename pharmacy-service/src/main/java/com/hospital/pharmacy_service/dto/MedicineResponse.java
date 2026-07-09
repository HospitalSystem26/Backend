package com.hospital.pharmacy_service.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicineResponse {

    private UUID id;
    private String name;
    private Integer quantity;
    private LocalDate expiryDate;
    private String supplier;
    private BigDecimal pricePerUnit;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Computed stock/expiry status — not stored in the database.
     * Values: "Out of Stock", "Expiring Soon", "Low Stock", "In Stock"
     * Matches the frontend Medicine interface status field exactly.
     */
    private String status;
}

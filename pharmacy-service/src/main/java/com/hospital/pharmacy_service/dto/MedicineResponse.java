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
}

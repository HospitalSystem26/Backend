package com.hospital.inventory_service.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record InventoryItemResponse(
        UUID id,
        String name,
        String category,
        Integer quantity,
        String unit,
        Integer reorderThreshold,
        String supplier,
        LocalDate lastRestockedDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}

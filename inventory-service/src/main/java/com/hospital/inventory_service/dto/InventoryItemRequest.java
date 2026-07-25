package com.hospital.inventory_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InventoryItemRequest(
        @NotBlank(message = "Item name is required")
        String name,

        @NotBlank(message = "Category is required")
        String category,

        @NotNull(message = "Quantity is required")
        @Min(value = 0, message = "Quantity must be zero or positive")
        Integer quantity,

        @NotBlank(message = "Unit is required")
        String unit,

        @NotNull(message = "Reorder threshold is required")
        @Min(value = 0, message = "Reorder threshold must be zero or positive")
        Integer reorderThreshold,

        @NotBlank(message = "Supplier name is required")
        String supplier
) {}

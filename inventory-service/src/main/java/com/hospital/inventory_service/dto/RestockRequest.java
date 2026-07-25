package com.hospital.inventory_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RestockRequest(
        @NotNull(message = "quantityAdded is required")
        @Min(value = 1, message = "quantityAdded must be positive")
        Integer quantityAdded
) {}

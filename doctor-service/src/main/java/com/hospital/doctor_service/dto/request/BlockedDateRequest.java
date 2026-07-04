package com.hospital.doctor_service.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class BlockedDateRequest {

    @NotNull(message = "Date is required")
    private LocalDate date;

    private String reason;
}

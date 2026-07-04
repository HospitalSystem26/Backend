package com.hospital.appointment_service.dto.request;

import com.hospital.appointment_service.domain.enums.CancellationReason;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CancelRequest {
    @NotNull(message = "Cancellation reason is required")
    private CancellationReason reason;
    private String note;
}

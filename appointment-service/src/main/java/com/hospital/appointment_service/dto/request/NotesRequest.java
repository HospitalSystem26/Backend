package com.hospital.appointment_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class NotesRequest {
    @NotBlank(message = "Notes cannot be blank")
    private String notes;
}

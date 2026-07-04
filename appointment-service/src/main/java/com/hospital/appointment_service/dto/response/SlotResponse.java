package com.hospital.appointment_service.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalTime;

@Data
@Builder
public class SlotResponse {
    private LocalTime startTime;
    private LocalTime endTime;
    private boolean available;
}

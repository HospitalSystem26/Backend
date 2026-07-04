package com.hospital.doctor_service.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Data
public class AvailabilityRequest {

    @NotNull(message = "Availability slots are required")
    private List<SlotRequest> slots;

    @Data
    public static class SlotRequest {
        @NotNull private DayOfWeek dayOfWeek;
        @NotNull private LocalTime startTime;
        @NotNull private LocalTime endTime;
    }
}

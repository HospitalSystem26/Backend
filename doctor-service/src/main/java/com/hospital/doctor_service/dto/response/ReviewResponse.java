package com.hospital.doctor_service.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class ReviewResponse {
    private UUID id;
    private UUID patientId;
    private String patientName;
    private Integer rating;
    private String comment;
    private String sentiment;
    private Boolean flagged;
    private LocalDateTime createdAt;
}

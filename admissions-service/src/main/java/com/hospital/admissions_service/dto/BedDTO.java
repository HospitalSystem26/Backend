package com.hospital.admissions_service.dto;

import com.hospital.admissions_service.domain.enums.BedStatus;

public record BedDTO(
        Long id,
        String ward,
        String bedNumber,
        BedStatus status
) {}

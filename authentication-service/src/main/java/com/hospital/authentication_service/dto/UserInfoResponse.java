package com.hospital.authentication_service.dto;

import com.hospital.authentication_service.domain.enums.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserInfoResponse(
        UUID id,
        String username,
        String email,
        Role role,
        boolean enabled,
        LocalDateTime createdAt
) {}

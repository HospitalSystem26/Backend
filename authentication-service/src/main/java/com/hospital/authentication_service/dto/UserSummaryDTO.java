package com.hospital.authentication_service.dto;

import com.hospital.authentication_service.domain.enums.Role;
import java.time.LocalDateTime;
import java.util.UUID;


/**
 * A safe projection of the User entity — never exposes the password hash,
 * verification tokens, or any other sensitive internal fields.
 */
public record UserSummaryDTO(
        UUID id,
        String username,
        String email,
        Role role,
        boolean enabled,
        LocalDateTime createdAt
) {}


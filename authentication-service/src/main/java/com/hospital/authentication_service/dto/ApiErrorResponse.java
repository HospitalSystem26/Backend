package com.hospital.authentication_service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(
        int status,
        String error,
        String message,
        LocalDateTime timestamp,
        Map<String, String> validationErrors
) {
    public static ApiErrorResponse of(int status, String error, String message) {
        return new ApiErrorResponse(status, error, message, LocalDateTime.now(), null);
    }

    public static ApiErrorResponse withValidation(int status, String error, String message, Map<String, String> validationErrors) {
        return new ApiErrorResponse(status, error, message, LocalDateTime.now(), validationErrors);
    }
}

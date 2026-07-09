package com.hospital.authentication_service.exception;

public class BootstrapAlreadyCompletedException extends RuntimeException {
    public BootstrapAlreadyCompletedException(String message) {
        super(message);
    }
}

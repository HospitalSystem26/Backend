package com.hospital.laboratory_service.service;

import com.hospital.laboratory_service.domain.enums.TestStatus;
import com.hospital.laboratory_service.exception.InvalidStatusTransitionException;
import org.springframework.stereotype.Component;

@Component
public class StatusTransitionValidator {

    public void validateTransition(TestStatus currentStatus, TestStatus newStatus) {
        if (currentStatus == newStatus) {
            return; // No change
        }

        switch (currentStatus) {
            case PENDING -> {
                if (newStatus != TestStatus.IN_PROGRESS && newStatus != TestStatus.CANCELLED && newStatus != TestStatus.COMPLETED) {
                    throw new InvalidStatusTransitionException("From PENDING, can only transition to IN_PROGRESS, COMPLETED, or CANCELLED");
                }
            }
            case IN_PROGRESS -> {
                if (newStatus != TestStatus.COMPLETED && newStatus != TestStatus.CANCELLED) {
                    throw new InvalidStatusTransitionException("From IN_PROGRESS, can only transition to COMPLETED or CANCELLED");
                }
            }
            case COMPLETED -> throw new InvalidStatusTransitionException("Cannot change status of a COMPLETED test");
            case CANCELLED -> throw new InvalidStatusTransitionException("Cannot change status of a CANCELLED test");
        }
    }
}

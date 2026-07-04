package com.hospital.billing_service.service.impl;

import com.hospital.billing_service.service.BillingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OverdueScheduler {

    private final BillingService billingService;

    /**
     * Runs daily at 1:00 AM.
     * Marks invoices older than 30 days that are still unpaid as OVERDUE.
     */
    @Scheduled(cron = "0 0 1 * * *")
    public void markOverdueInvoices() {
        log.info("Running overdue invoice check...");
        billingService.markOverdueInvoices();
    }
}

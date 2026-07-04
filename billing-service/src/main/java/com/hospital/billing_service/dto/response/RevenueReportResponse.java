package com.hospital.billing_service.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class RevenueReportResponse {
    private Double totalRevenue;
    private String currency;
    private Long outstandingInvoices;
    private LocalDateTime from;
    private LocalDateTime to;
}

package com.hospital.pharmacy_service.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicinePriceResponse {

    private UUID id;
    private BigDecimal pricePerUnit;
}

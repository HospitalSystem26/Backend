package com.hospital.billing_service.event;

import com.hospital.billing_service.domain.entity.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class BillGeneratedEventPublisher {

    private final KafkaTemplate<String, BillGeneratedEvent> kafkaTemplate;

    @Value("${notification.kafka.topics.bill-generated:bill-generated}")
    private String billGeneratedTopic;

    public void publishBillGenerated(Invoice invoice) {
        try {
            BillGeneratedEvent event = new BillGeneratedEvent(
                    invoice.getId(),
                    invoice.getPatientId(),
                    invoice.getPatientEmail(),
                    BigDecimal.valueOf(invoice.getTotalAmount()),
                    LocalDateTime.now()
            );
            kafkaTemplate.send(billGeneratedTopic, invoice.getId().toString(), event);
            log.info("Published bill-generated event for billId={}", invoice.getId());
        } catch (Exception e) {
            log.error("Failed to publish bill-generated event for billId={}: {}", invoice.getId(), e.getMessage());
        }
    }
}

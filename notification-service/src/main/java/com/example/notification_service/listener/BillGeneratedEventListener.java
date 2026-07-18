package com.example.notification_service.listener;

import com.example.notification_service.domain.entity.BillGeneratedEvent;
import com.example.notification_service.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BillGeneratedEventListener {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "${notification.kafka.topics.bill-generated}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "billGeneratedListenerFactory"
    )
    public void handleBillGenerated(BillGeneratedEvent event) {
        log.info("Received bill-generated event for bill {}", event.billId());
        notificationService.sendBillGenerated(event);
    }
}

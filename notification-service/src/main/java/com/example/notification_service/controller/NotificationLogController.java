package com.example.notification_service.controller;

import com.example.notification_service.domain.entity.NotificationLog;
import com.example.notification_service.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class NotificationLogController {

    private final NotificationLogRepository logRepository;

    @GetMapping({"/notifications/logs", "/api/v1/notifications/logs"})
    public List<NotificationLog> findAll(@RequestParam(required = false) String recipientEmail) {
        if (recipientEmail == null || recipientEmail.isBlank()) {
            return logRepository.findAll();
        }
        return logRepository.findByRecipientEmailOrderByCreatedAtDesc(recipientEmail);
    }

    @GetMapping("/api/v1/notifications/my-notifications")
    public List<NotificationLog> getMyNotifications(@RequestParam String recipientEmail) {
        return logRepository.findByRecipientEmailOrderByCreatedAtDesc(recipientEmail);
    }

    @PatchMapping("/api/v1/notifications/{id}/read")
    public ResponseEntity<NotificationLog> markAsRead(@PathVariable UUID id) {
        return logRepository.findById(id)
                .map(log -> {
                    log.setRead(true);
                    return ResponseEntity.ok(logRepository.save(log));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}

package com.example.notification_service.controller;

import com.example.notification_service.domain.entity.NotificationLog;
import com.example.notification_service.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications/logs")
@RequiredArgsConstructor
public class NotificationLogController {

    private final NotificationLogRepository logRepository;

    @GetMapping
    public List<NotificationLog> findAll(@RequestParam(required = false) String recipientEmail) {
        if (recipientEmail == null || recipientEmail.isBlank()) {
            return logRepository.findAll();
        }
        return logRepository.findByRecipientEmailOrderByCreatedAtDesc(recipientEmail);
    }
}

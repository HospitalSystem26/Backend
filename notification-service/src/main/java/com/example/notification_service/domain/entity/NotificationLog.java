package com.example.notification_service.domain.entity;

import com.example.notification_service.domain.enums.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notification_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String eventId;

    @Column(nullable = false)
    private String recipientEmail;

    @Column(nullable = false)
    private String notificationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationStatus status;

    @Column(length = 1000)
    private String errorMessage;

    @Column(nullable = false)
    private boolean isRead = false;

    @CreationTimestamp
    private LocalDateTime createdAt;

    public static NotificationLog success(String eventId, String recipientEmail, String notificationType) {
        return NotificationLog.builder()
                .eventId(eventId)
                .recipientEmail(recipientEmail)
                .notificationType(notificationType)
                .status(NotificationStatus.SENT)
                .build();
    }

    public static NotificationLog failure(
            String eventId,
            String recipientEmail,
            String notificationType,
            String errorMessage
    ) {
        return NotificationLog.builder()
                .eventId(eventId)
                .recipientEmail(recipientEmail)
                .notificationType(notificationType)
                .status(NotificationStatus.FAILED)
                .errorMessage(errorMessage)
                .build();
    }
}

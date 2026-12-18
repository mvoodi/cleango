package com.cleango.notification.dto;

import com.cleango.notification.domain.NotificationType;
import java.time.Instant;

/** A notification in the notification center. */
public record NotificationView(
    Long id, NotificationType type, String title, String body, String link, boolean read,
    Instant createdAt) {
}

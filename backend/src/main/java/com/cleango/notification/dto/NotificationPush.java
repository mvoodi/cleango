package com.cleango.notification.dto;

/** What the browser receives over WebSocket when a notification appears. */
public record NotificationPush(NotificationView notification, long unreadCount) {
}

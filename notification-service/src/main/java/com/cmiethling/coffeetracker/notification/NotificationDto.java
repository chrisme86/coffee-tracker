package com.cmiethling.coffeetracker.notification;

import java.time.Instant;

// response of GET /notifications
public record NotificationDto(long id, long personId, NotificationType type, String message, Instant createdAt) {
}

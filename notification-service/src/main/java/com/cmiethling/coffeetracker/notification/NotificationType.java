package com.cmiethling.coffeetracker.notification;

// stored as text (@Enumerated(STRING)), so reordering the constants does not change existing rows
public enum NotificationType {
    BALANCE_LOW,
    PAYMENT_RECEIVED
}

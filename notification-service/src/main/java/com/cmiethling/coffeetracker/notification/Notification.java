package com.cmiethling.coffeetracker.notification;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

// JPA fills the fields via reflection, the no-args constructor leaves them unset
@SuppressWarnings("NotNullFieldNotInitialized")
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only
public class Notification {

    // null until the database assigned it on insert
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    private long personId;

    @Enumerated(EnumType.STRING)
    private NotificationType type;

    private String message;

    // time of the event in the tracker, not of receiving it
    private Instant createdAt;

    public Notification(final long personId, final NotificationType type, final String message, final Instant createdAt) {
        this.personId = personId;
        this.type = type;
        this.message = message;
        this.createdAt = createdAt;
    }
}

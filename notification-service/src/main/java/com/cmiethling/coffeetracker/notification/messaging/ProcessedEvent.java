package com.cmiethling.coffeetracker.notification.messaging;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

// written only via ProcessedEventRepository.markProcessed, the entity is needed for the repository and the schema check
@SuppressWarnings("NotNullFieldNotInitialized")
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only
public class ProcessedEvent {

    @Id
    private UUID eventId;

    private Instant processedAt;
}

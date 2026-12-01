package com.cmiethling.coffeetracker.tracker.outbox;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

// one event waiting to be sent, or already sent when publishedAt is set
@SuppressWarnings("NotNullFieldNotInitialized")
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only
public class OutboxEvent {

    // order of sending
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    private UUID eventId;

    private String eventType;

    private String routingKey;

    // the event as JSON, stored in a jsonb column
    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;

    private Instant createdAt;

    private @Nullable Instant publishedAt;

    public OutboxEvent(final UUID eventId, final String eventType, final String routingKey, final String payload, final Instant createdAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.routingKey = routingKey;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public void markPublished(final Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}

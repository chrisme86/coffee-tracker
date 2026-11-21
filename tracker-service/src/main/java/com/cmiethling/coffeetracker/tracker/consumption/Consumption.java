package com.cmiethling.coffeetracker.tracker.consumption;

import jakarta.persistence.Entity;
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
public class Consumption {

    // null until the database assigned it on insert
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    // plain ids instead of @ManyToOne: no lazy loading, other features are reached via their services
    private long personId;

    private long productId;

    // snapshot at booking time, later product changes don't touch old bookings
    private String productName;

    private int priceCents;

    private Instant consumedAt;

    public Consumption(final long personId, final long productId, final String productName, final int priceCents, final Instant consumedAt) {
        this.personId = personId;
        this.productId = productId;
        this.productName = productName;
        this.priceCents = priceCents;
        this.consumedAt = consumedAt;
    }
}

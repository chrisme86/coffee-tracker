package com.cmiethling.coffeetracker.tracker.payment;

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
public class Payment {

    // null until the database assigned it on insert
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    private long personId;

    private int amountCents;

    private Instant paidAt;

    public Payment(final long personId, final int amountCents, final Instant paidAt) {
        this.personId = personId;
        this.amountCents = amountCents;
        this.paidAt = paidAt;
    }
}

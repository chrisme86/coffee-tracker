package com.cmiethling.coffeetracker.events;

import java.time.Instant;

// the balance fell below the threshold with this booking; carries the name, so consumers need no call back
public record BalanceLowEvent(long personId, String personName, long balanceCents, long thresholdCents, Instant occurredAt) implements TrackerEvent {

    public static final String ROUTING_KEY = "balance.low";
}

package com.cmiethling.coffeetracker.events;

import java.time.Instant;

// a product was booked for a person
public record CoffeeConsumedEvent(long consumptionId, long personId, String productName, long priceCents, Instant consumedAt) implements TrackerEvent {

    public static final String ROUTING_KEY = "coffee.consumed";
}

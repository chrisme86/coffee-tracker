package com.cmiethling.coffeetracker.events;

import java.time.Instant;

// a person paid money into the coffee fund
public record PaymentReceivedEvent(long paymentId, long personId, long amountCents, Instant paidAt) implements TrackerEvent {

    public static final String ROUTING_KEY = "payment.received";
}

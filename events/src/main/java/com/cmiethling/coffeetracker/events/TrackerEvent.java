package com.cmiethling.coffeetracker.events;

// sealed: a switch over all events is checked for completeness by the compiler
public sealed interface TrackerEvent permits CoffeeConsumedEvent, PaymentReceivedEvent, BalanceLowEvent {

    // topic exchange all tracker events are sent to, consumers bind their queues by routing key
    String EXCHANGE = "coffee.events";
}

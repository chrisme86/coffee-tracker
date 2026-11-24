package com.cmiethling.coffeetracker.tracker.balance;

import org.springframework.boot.context.properties.ConfigurationProperties;

// coffee.balance.* from application.yml
// lowThresholdCents: a booking that takes the balance below this value sends BalanceLow
@ConfigurationProperties("coffee.balance")
public record BalanceProperties(long lowThresholdCents) {
}

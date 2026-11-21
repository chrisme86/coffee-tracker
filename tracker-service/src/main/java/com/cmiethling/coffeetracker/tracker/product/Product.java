package com.cmiethling.coffeetracker.tracker.product;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

// JPA fills the fields via reflection, the no-args constructor leaves them unset
@SuppressWarnings("NotNullFieldNotInitialized")
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA only
public class Product {

    // null until the database assigned it on insert
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    private String name;

    // current price; bookings store the price at booking time themselves
    private int priceCents;

    public Product(final String name, final int priceCents) {
        this.name = name;
        this.priceCents = priceCents;
    }

    public void change(final String name, final int priceCents) {
        this.name = name;
        this.priceCents = priceCents;
    }
}

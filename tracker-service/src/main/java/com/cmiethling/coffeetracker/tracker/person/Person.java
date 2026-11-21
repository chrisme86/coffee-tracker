package com.cmiethling.coffeetracker.tracker.person;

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
public class Person {

    // null until the database assigned it on insert
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private @Nullable Long id;

    private String name;

    private boolean active;

    public Person(final String name) {
        this.name = name;
        this.active = true;
    }

    // soft delete: bookings keep referring to this person
    public void deactivate() {
        this.active = false;
    }

    public void reactivate() {
        this.active = true;
    }
}

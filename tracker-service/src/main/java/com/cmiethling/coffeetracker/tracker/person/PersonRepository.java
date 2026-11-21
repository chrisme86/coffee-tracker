package com.cmiethling.coffeetracker.tracker.person;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// queries are derived from the method names by Spring Data
public interface PersonRepository extends JpaRepository<Person, Long> {

    List<Person> findAllByOrderByName();

    List<Person> findAllByActiveOrderByName(boolean active);
}

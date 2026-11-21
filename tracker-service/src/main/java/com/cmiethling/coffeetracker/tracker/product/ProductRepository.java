package com.cmiethling.coffeetracker.tracker.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// queries are derived from the method names by Spring Data
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByOrderByName();
}

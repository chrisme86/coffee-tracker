package com.cmiethling.coffeetracker.tracker.consumption;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ConsumptionRepository extends JpaRepository<Consumption, Long> {

    // id as tie-breaker for bookings with the same timestamp
    List<Consumption> findAllByPersonIdOrderByConsumedAtDescIdDesc(long personId);

    // coalesce: sum over no rows is null
    @Query("select coalesce(sum(c.priceCents), 0L) from Consumption c where c.personId = :personId")
    long sumPriceCentsByPersonId(long personId);
}
